// editor3d.js
// Si eres el encargado de mantener esto, buena suerte
//voy a comentar con detenimiento para ahorrarte trabajo





//nota
//vaadin llama a init(div,stlUrl, stateJson,debug, readOnly) y aqui monto el three
//el state se guarda en tfg.state y se manda a Java con CustomEvent cuando toca
//ojo con los limites de escala (volumen impresion) + cortes (solo visual) + undo/redo (snapshots)
//si alguien toca esto y se rompe, normalmente es por listeners o por el stateJson





(function () {
  if (!window.tfgEditor3d) window.tfgEditor3d = {};

  let _cargando =null;

  //gran mejora de rendiemiento, cache en memoria, asi evita re-descargar y re-parsear STL al reabrir
  const _stlGeomCache =new Map();


  async function _loadStlCached(STLLoader, stlUrl) {
    if (!stlUrl) throw new Error("stlUrl vacío");

    if (_stlGeomCache.has(stlUrl)) {
      return _stlGeomCache.get(stlUrl);
    }

    const p=new Promise(function (resolve, reject) {
      const loader= new STLLoader();
      loader.load(
        stlUrl,
        function (g) { resolve(g); },
        undefined,
        function (err) { reject(err); }
      );
    });


    _stlGeomCache.set(stlUrl, p);
    return p;

  }


  async function cargarThree() {
    if (_cargando) return _cargando;


    _cargando =(async () => {
      const THREE =await import("https://esm.sh/three@0.160.0");
      const { OrbitControls }= await import("https://esm.sh/three@0.160.0/examples/jsm/controls/OrbitControls.js");
      const { STLLoader }=await import("https://esm.sh/three@0.160.0/examples/jsm/loaders/STLLoader.js");
      const { TransformControls }= await import("https://esm.sh/three@0.160.0/examples/jsm/controls/TransformControls.js");
      return { THREE,OrbitControls,STLLoader, TransformControls };
    })();

    return _cargando;
  }




  function _defaultState() {

    return {
      transform: { scale: 1.0,rotX: 0,rotY: 0, rotZ: 0,pos: [0, 0, 0] },
      cuts: []
    };

  }

  function _safeParse(stateJson) {

    if (!stateJson) return null;
    if (typeof stateJson === "string") {
      try { return JSON.parse(stateJson); } catch (e) { return null; }
    }
    return stateJson;

  }

  function _clamp(n,a, b) {

    if (n < a) return a;

    if (n > b) return b;
    return n;
  }

  //Este es el volumen de impresion que puede tener una impresora,si quieres ajustarlo a una impresora concreta, cambia estos 3 valores
  //la he puesto con las medidas de la ender 3 --> 220 x 220 x 250
  var BUILD_X=220;
  var BUILD_Y=220;
  var BUILD_Z=250;



  //la escala esta limitada por volumen pero con "tamaño efectivo" ya qye cuando hay cortes (clipping),
  //El clipping aquí es visual (no genera un STL nuevo), pero el usuario quiere que la parte visible
  //pueda seguir escalándose si se hace más pequeña al cortar
  //de modo que para eso calculamos un bbox aproximado SOLO con vértices que sobreviven a los planos
  //Si luego se quita un plano y el modelo "crece",se hace re-clamp automático para que vuelva a caber


  //modificacion para elegir el lado del plano que conservar

  function _cutsKey(cuts) {
    if (!Array.isArray(cuts) || cuts.length === 0) {
      return "";}


    var parts=[];

    for (var i =0; i < cuts.length; i++) {

      var c=cuts[i] || {};
      var inv = !!c.invert ? "1" : "0";

      if (c.type === "free") {
        var n =Array.isArray(c.normal) ? c.normal : [];
        parts.push(
          "f:" +
          Number(n[0] || 0).toFixed(4) + "," +
          Number(n[1] || 0).toFixed(4) + "," +
          Number(n[2] || 0).toFixed(4) + "|" +
          Number(c.constant || 0).toFixed(4) + "|" +
          inv
        );
      } else {
        parts.push(
          "a:" +
          String(c.axis || "Z") + "|" +
          Number(c.valueMm || 0).toFixed(4) + "|" +
          inv
        );
    }
  }


  return parts.join(";");
}




  //esto construye planos de clipping en coordenadas LOCALES del modelo

  function _buildLocalClippingPlanes(THREE, cuts) {
    var out=[];
    if (!THREE || !Array.isArray(cuts) || cuts.length === 0){return out;}

    for (var i = 0; i < cuts.length; i++) {
      var c =cuts[i] || {};
      var p =null;

    
      if (c.type === "free" && Array.isArray(c.normal) && c.normal.length >= 3) {

        var nx =Number(c.normal[0]);
        var ny= Number(c.normal[1]);
        var nz =Number(c.normal[2]);
        var cc = Number(c.constant);
        if (isFinite(nx) && isFinite(ny) && isFinite(nz) && isFinite(cc)) {

          var n=new THREE.Vector3(nx, ny,nz);
          if (n.lengthSq() > 1e-12) {
            n.normalize();
            p = new THREE.Plane(n, cc);
          }

        }

      }

      
      if (!p) {
        var axis=(c.axis === "X" || c.axis === "Y" || c.axis === "Z") ? c.axis : "Z";
        var valueMm =Number(c.valueMm || 0);
        p = _makeLocalPlane(THREE, axis, valueMm);
      }
      p= _maybeInvertPlane(p, !!c.invert);
      if (p) out.push(p);
    }

    return out;
  }



// esta calcula un bbox SOLO con los vértices "visibles" según los planos, cuidado, por motivos de rendimiento
//recorre todos los vértices O(n),por eso solo se recalcula cuando cambian los cortes


  function _computeEffectiveBaseSize(THREE, mesh, cuts, fallbackBaseSize) {
    if (!THREE || !mesh || !mesh.geometry || !mesh.geometry.attributes) return fallbackBaseSize || null;

    if (!Array.isArray(cuts) || cuts.length === 0) return fallbackBaseSize || null;


    var pos = mesh.geometry.attributes.position;

    if (!pos || !pos.array) return fallbackBaseSize || null;

    var planes = _buildLocalClippingPlanes(THREE, cuts);
    if (!planes || planes.length === 0) return fallbackBaseSize || null;

    var arr=pos.array;
    var v =new THREE.Vector3();

    var minx =Infinity, miny = Infinity, minz = Infinity;
    var maxx= -Infinity, maxy = -Infinity, maxz = -Infinity;
    var kept= 0;

    

    for (var i =0; i < arr.length; i += 3) {
      v.set(arr[i], arr[i + 1], arr[i + 2]);

      var ok =true;
      for (var j = 0; j < planes.length; j++) {
        var pl =planes[j];
        var d = pl.normal.dot(v) + pl.constant;
        if (d > 1e-9) { ok = false; break; }
      }

      if (!ok) continue;

      kept++;
      if (v.x < minx) minx= v.x;
      if (v.y < miny) miny=v.y;
      if (v.z < minz) minz= v.z;
      if (v.x > maxx) maxx=v.x;
      if (v.y > maxy) maxy= v.y;
      if (v.z > maxz) maxz= v.z;
    }

    
    if (kept <= 8 || !isFinite(minx) || !isFinite(maxx)) return fallbackBaseSize || null;

    var size =new THREE.Vector3(maxx - minx, maxy - miny, maxz - minz);

    if (!isFinite(size.x) || !isFinite(size.y) || !isFinite(size.z)) return fallbackBaseSize || null;

    if (size.x <= 1e-6 || size.y <= 1e-6 || size.z <= 1e-6) return fallbackBaseSize || null;

    return size;
  }


  //esta es la que si el usuario quita un corte y el modelo deja de caber,
// baja la escala para que vuelva a entrar en BUILD_X/Y/Z
  function _getLimitBaseSize(tfg) {
    if (!tfg) return null;
    var cuts=(tfg.state && Array.isArray(tfg.state.cuts)) ? tfg.state.cuts : [];
    if (cuts.length > 0 && tfg.effectiveBaseSize) return tfg.effectiveBaseSize;
    return tfg.baseSize || null;
  }






//recalcula el tamaño efectivo solo cuando cambian los cortes ya que  computeEffectiveBaseSize recorre TODOS los vertices a coste O(n)
//de modo que no puedo hacerlo en cada frame
// basicamente si no hay cortes => effectiveBaseSize = null (se usa tfg.baseSize normal)
// pero si si hay cortes => effectiveBaseSize = bbox aproximado de la parte visible (para limitar escala correctamente)
// asi hago que _cutsKeyLimit evite recalcular si los cuts no han cambiado




  function _refreshEffectiveBaseSize(tfg) {

    if (!tfg || !tfg.THREE || !tfg.mesh) return;

    var cuts=(tfg.state && Array.isArray(tfg.state.cuts)) ? tfg.state.cuts : [];

    var key= _cutsKey(cuts);


    if (tfg._cutsKeyLimit === key) return;

    tfg._cutsKeyLimit = key;



    if (cuts.length === 0) {

      tfg.effectiveBaseSize = null;
      return;

    }

    tfg.effectiveBaseSize=_computeEffectiveBaseSize(tfg.THREE,tfg.mesh, cuts,tfg.baseSize);

  }




//si el usuario quita un corte y el modelo deja de caber,
// bajo la escala para que vuelva a entrar en BUILD_X/Y/Z
  function _enforceScaleBuildLimit(container,tfg, why) {

    if (!tfg || !tfg.mesh) return;

    var base= _getLimitBaseSize(tfg);
    if (!base) return;

    var maxS =_maxScaleForBuildVolume(base);

    if (!isFinite(maxS) || maxS <= 0) return;

    var cur=1.0;
    try { cur =Number((tfg.state && tfg.state.transform && tfg.state.transform.scale) || tfg.mesh.scale.x || 1.0); } catch (_) { cur= 1.0; }

    if (!isFinite(cur) || cur <= 0) cur=1.0;

    if (cur > maxS + 1e-9) {
      tfg.mesh.scale.set(maxS,maxS, maxS);

      if (tfg.state && tfg.state.transform) tfg.state.transform.scale =maxS;

      _log(container, tfg, "WARN","Re-escala automatica: el modelo ya no cabia tras cambiar cortes", {
        why: String(why || ""),
        prevScale: cur,
        appliedScale: maxS,
        limitBaseSize: { x: base.x,y: base.y, z: base.z },
        build: { x: BUILD_X, y: BUILD_Y, z: BUILD_Z }
      });

      _emitState(container, tfg,"scale_reclamp_after_cut_change");
    }
  }







  //esta calcula una escala maxima para que el modelo (sin deformar) quepa en el volumen de impresion
  function _maxScaleForBuildVolume(baseSize) {
    if (!baseSize) return Infinity;
    var sx= Number(baseSize.x || 0);
    var sy=Number(baseSize.y || 0);

    var sz= Number(baseSize.z || 0);

    if (!isFinite(sx) || !isFinite(sy) || !isFinite(sz) || sx <= 0 || sy <= 0 || sz <= 0) return Infinity;

    var fx =BUILD_X / sx;

    var fy= BUILD_Y / sy;
    var fz= BUILD_Z / sz;

    var m=Math.min(fx,fy, fz);

    if (!isFinite(m) || m <= 0) return Infinity;

    return m;
  }








//el clamp basico O(1)
  function _clampScaleToBuildVolumeFast(baseSize,desiredScale) {
    var s=Number(desiredScale || 1);

    if (!isFinite(s) || s <= 0) return desiredScale;

    var m =_maxScaleForBuildVolume(baseSize);
    if (!isFinite(m) || m <= 0) return desiredScale;

    if (s <= m) return s;

    
    return m;

  }


//el clamp caro se usa si no tengo un baseSize fiable o quiero medir el objeto real
  function _clampScaleToBuildVolume(THREE, mesh, desiredScale) {

    if (!THREE || !mesh) return desiredScale;

  
    var ox =Number(mesh.scale.x || 1);

    var oy= Number(mesh.scale.y || 1);
    var oz= Number(mesh.scale.z || 1);

  
    mesh.scale.set(desiredScale, desiredScale, desiredScale);

    try { mesh.updateMatrixWorld(true); } catch (e) {}

    var box =new THREE.Box3().setFromObject(mesh);
    var size=new THREE.Vector3();

    box.getSize(size);

  
    mesh.scale.set(ox,oy, oz);

    try { mesh.updateMatrixWorld(true); } catch (e2) { }

    
    if (!isFinite(size.x) || !isFinite(size.y) || !isFinite(size.z)) return desiredScale;


    
    if (size.x <= BUILD_X && size.y <= BUILD_Y && size.z <= BUILD_Z) return desiredScale;

    var fx=BUILD_X / (size.x || 1);
    var fy= BUILD_Y / (size.y || 1);

    var fz=BUILD_Z / (size.z || 1);

    var f = Math.min(1, fx, fy, fz);

    var clamped =desiredScale * f;

    if (!isFinite(clamped) || clamped <= 0) return desiredScale;
    return clamped;
  }

// normaliza a [-180,180]
  function _normDeg(deg) {
    let d =Number(deg || 0);
    while (d > 180) d -=360;
    while (d < -180) d += 360;
    if (!isFinite(d)) d= 0;
    return d;
  }



  function _emit(container,name, detail) {
    try {
      container.dispatchEvent(new CustomEvent(name, { detail: detail || {}, bubbles: true }));
    } catch (e) { }
  }





  function _log(container,tfg, level,msg, data) {

    if (!tfg || !tfg.debug) return;

    const d=(data == null ? "" : (typeof data === "string" ? data : JSON.stringify(data)));

    _emit(container, "__tfg_log", { level: level || "INFO", msg: msg || "", data: d });

    try {
      const fn = (level === "ERROR") ? console.error : (level === "WARN" ? console.warn : console.log);
      fn("[tfgEditor3d]", msg || "", data || "");
    } catch (e) {}
  }



//emite el state actual json hacia fuera:
// __tfg_state_changed  vadin lo captura y lo guarda en el borrador
  function _emitState(container, tfg, reason) {


    if (!container || !tfg || !tfg.state) return;

    let st = "";
    try { st = JSON.stringify(tfg.state); } catch (e) { return; }

   
    const r = String(reason || "");
    const now = Date.now();

    if (tfg._lastEmit === st && r !== "drag_end" && r !== "save" && !r.startsWith("cut_")) {
      return;
    }

    if (tfg._lastEmitAt && (now - tfg._lastEmitAt) < 120 && r === "drag") {
      return;
    }

    tfg._lastEmit =st;
    tfg._lastEmitAt= now;

    _emit(container, "__tfg_state_changed", { state: st, reason: r });

    
    if (!tfg.readOnly) _historyPush(container,tfg,r);

  }







  // estas siguientes son del historial undo/redo
  // no se guarda cada "drag" ya quye seria infinito, solo al soltar o acciones concretas
 
  function _historyInit(tfg) {
    tfg._histPast =[];
    tfg._histFuture= [];
    tfg._histMax =60;
    tfg._histLock =false;
    tfg._histLast="";
  }




  function _historyPush(container,tfg, reason) {
    if (!tfg || !tfg.state) return;

    if (tfg._histLock) return;

    
    var r= String(reason || "");

    if (r === "drag") return;

    var st = "";
    try { st = JSON.stringify(tfg.state); } catch (e) { return; }
    if (!st) return;

    

    if (st === tfg._histLast) return;
    tfg._histLast=st;


    tfg._histPast.push(st);
    if (tfg._histPast.length > tfg._histMax) {
      tfg._histPast.shift();
    }
    
    tfg._histFuture.length=0;
  }



  function _historyApply(container,tfg, jsonState, reason) {
    if (!tfg || !jsonState) return;
    tfg._histLock = true;
    try {
      window.tfgEditor3d.setState(container, jsonState);
    } finally {
      tfg._histLock = false;
    }
  }




  function _historyCanUndo(tfg) {
    return tfg && tfg._histPast && tfg._histPast.length > 1;
  }



  function _historyCanRedo(tfg) {
    return tfg && tfg._histFuture && tfg._histFuture.length > 0;
  }




  function _historyUndo(container, tfg) {
    if (!_historyCanUndo(tfg)) return;

    var cur=tfg._histPast.pop();
    if (cur) tfg._histFuture.push(cur);

    var prev =tfg._histPast[tfg._histPast.length - 1];
    if (!prev) return;



    _historyApply(container, tfg, prev, "undo");
    _log(container, tfg, "INFO","Undo");

  }




  function _historyRedo(container, tfg) {
    if (!_historyCanRedo(tfg)) return;

    var next=tfg._histFuture.pop();

    if (!next) return;

    tfg._histPast.push(next);


    tfg._histLast =next;

    _historyApply(container, tfg, next,"redo");
    _log(container, tfg, "INFO","Redo");
  }



  function _axisNormal(THREE, axis) {
    if (axis === "X") return new THREE.Vector3(1,0, 0);
    if (axis === "Y") return new THREE.Vector3(0,1,0);
    return new THREE.Vector3(0, 0, 1);
  }



  
  function _makeLocalPlane(THREE, axis, valueMm) {

    const n =_axisNormal(THREE,axis);
    const v=Number(valueMm || 0);

    return new THREE.Plane(n, -v);

  }

  function _maybeInvertPlane(plane,invert) {
    if (!plane) return plane;
    if (!invert) return plane;
    return plane.clone().negate();
  }


 // Aplica state.transform al mesh para la pos,la rotacion y la escala
  
  function _applyStateToMesh(THREE, mesh, state) {

    if (!mesh || !state) return;

    if (!state.transform) state.transform = {};
    const t=state.transform;

   
    let p =t.pos;
    if (!Array.isArray(p) || p.length < 3) p= [0,0, 0];

    mesh.position.set(Number(p[0] || 0), Number(p[1] || 0), Number(p[2] || 0));


    
    const rx =_normDeg(t.rotX);
    const ry=_normDeg(t.rotY);
    const rz = _normDeg(t.rotZ);


    mesh.rotation.set(
      THREE.MathUtils.degToRad(rx),
      THREE.MathUtils.degToRad(ry),
      THREE.MathUtils.degToRad(rz)
    );


    
    let s=Number(t.scale || 1.0);
    if (!isFinite(s) || s < 0.01) s =1.0;
    s= _clamp(s, 0.001,50.0);
    mesh.scale.set(s,s, s);


    
    t.rotX = rx;t.rotY = ry; t.rotZ = rz;t.scale =s;
    t.pos =[mesh.position.x, mesh.position.y, mesh.position.z];


  }

  function _readMeshToState(THREE, mesh, state) {
    if (!mesh || !state) return;

    if (!state.transform) state.transform ={};

    const t= state.transform;

    
    t.pos =[mesh.position.x, mesh.position.y, mesh.position.z];

    

    t.rotX = _normDeg(THREE.MathUtils.radToDeg(mesh.rotation.x));

    t.rotY=_normDeg(THREE.MathUtils.radToDeg(mesh.rotation.y));

    t.rotZ= _normDeg(THREE.MathUtils.radToDeg(mesh.rotation.z));

  
    let s =Number(mesh.scale.x);

    if (!isFinite(s) || s < 0.01) s= 1.0;
    s = _clamp(s, 0.001, 50.0);

    t.scale= s;
  }

function _updateDebugSizeBox(container,tfg) {
  if (!container || !tfg || !tfg.THREE || !tfg.mesh) return;

  var THREE=tfg.THREE;
  var debugEl= container.querySelector(".debug-size-box");

  if (!debugEl) {

    debugEl=document.createElement("div");
    debugEl.className="debug-size-box";
    debugEl.style.position="absolute";
    debugEl.style.right="12px";
    debugEl.style.top="12px";
    debugEl.style.padding="8px 10px";
    debugEl.style.background="rgba(0,0,0,0.70)";
    debugEl.style.color="#fff";
    debugEl.style.fontFamily="system-ui,-apple-system,Segoe UI,Roboto,Arial";
    debugEl.style.fontSize="12px";
    debugEl.style.borderRadius="10px";
    debugEl.style.zIndex="30";
    debugEl.style.pointerEvents="none";
    container.appendChild(debugEl);
    
  }

  try {
    tfg.mesh.updateMatrixWorld(true);

    var box=new THREE.Box3().setFromObject(tfg.mesh);

    var size= new THREE.Vector3();
    box.getSize(size);

    var sc= 1.0;
    try { sc =Number((tfg.state && tfg.state.transform && tfg.state.transform.scale) || tfg.mesh.scale.x || 1.0); } catch (_) { sc=1.0; }

    debugEl.textContent=
      "X:"+size.x.toFixed(2)+
      " | Y:"+size.y.toFixed(2)+
      " | Z:"+size.z.toFixed(2)+
      " | S:"+Number(sc).toFixed(4);
  } catch (e) {

    debugEl.textContent="No pude medir el modelo";
  }
}

// la ui
function _createOverlay(container, isEditor) {

  const root= document.createElement("div");

  root.style.position ="absolute";
  root.style.left="12px";
  root.style.top = "12px";
  root.style.display = "flex";
  root.style.flexDirection ="column";
  root.style.gap= "10px";
  root.style.pointerEvents = "none";



  const pill=document.createElement("div");

  pill.style.padding ="8px 10px";
  pill.style.borderRadius ="999px";
  pill.style.background = "rgba(0,0,0,0.55)";
  pill.style.color = "#fff";
  pill.style.fontFamily= "system-ui,-apple-system, Segoe UI,Roboto, Arial";
  pill.style.fontSize = "12px";
  pill.style.opacity ="0.95";
  pill.textContent = isEditor
    ? "Editor: Arrastra gizmo | WASD mueve cámara | Ctrl+S guarda"
    : "Visor: WASD mueve cámara | Rueda zoom | Click+arrastrar órbita";

  root.appendChild(pill);


  if (!document.getElementById("tfg_overlay_css")) {
    const st= document.createElement("style");
    st.id="tfg_overlay_css";
    st.textContent=
      "/* editor3d overlay: estilos rápidos */\n" +
      ".tfgPanel{pointer-events:auto;width:280px;padding:10px;border-radius:14px;" +
      "background:rgba(255,255,255,.92);border:1px solid rgba(0,0,0,.10);" +
      "box-shadow:0 8px 22px rgba(0,0,0,.10);backdrop-filter:blur(6px);" +
      "font-family:system-ui,-apple-system,Segoe UI,Roboto,Arial;font-size:13px;color:rgba(0,0,0,.88)}\n" +

      ".tfgPanel .ttl{font-weight:700;margin-bottom:8px}\n" +
      ".tfgPanel .row{display:flex;gap:8px;align-items:center;margin-bottom:10px;flex-wrap:wrap}\n" +
      ".tfgPanel .btn{padding:6px 10px;border-radius:10px;border:1px solid rgba(0,0,0,.15);background:#fff;cursor:pointer}\n" +
      ".tfgPanel .btn.b{font-weight:700}\n" +
      ".tfgPanel .sub{opacity:.85;font-size:12px;margin-bottom:8px}\n" +
      ".tfgPanel .cuts{display:flex;flex-direction:column;gap:6px}\n" +

      ".tfgPanel .sel{flex:0 0 70px;padding:6px 8px;border-radius:10px;border:1px solid rgba(0,0,0,.15);background:#fff}\n" +
      ".tfgPanel .inp{flex:1;padding:6px 8px;border-radius:10px;border:1px solid rgba(0,0,0,.15)}\n" +
      ".tfgPanel .mm{opacity:.75}\n";
    document.head.appendChild(st);
  }

  function _mk(tag, cls, txt) {
    const e =document.createElement(tag);
    if (cls) e.className =cls;
    if (txt != null) e.textContent= txt;
    return e;
  }

  function _btn(label, act, isBold) {
    const b= _mk("button", "btn" + (isBold ? " b" : ""), label);
    b.setAttribute("data-act", act);
    return b;
  }

  function _row() { return _mk("div", "row"); }

  let panel= null;

  if (isEditor) {

    panel= _mk("div", "tfgPanel");

    
    panel.appendChild(_mk("div","ttl", "Herramientas"));

    const r1 = _row();
    const bUndo= _btn("↶", "undo", true);
    bUndo.title = "Retroceder (Ctrl+Z)";
    const bRedo=_btn("↷", "redo", true);
    bRedo.title= "Avanzar (Ctrl+Y)";



    const bFree= _btn("Corte libre", "cut_free_toggle", false);
    bFree.title ="Corte libre (traza una línea)";
    bFree.style.flex= "1";



    r1.appendChild(bUndo);
    r1.appendChild(bRedo);
    r1.appendChild(bFree);
    panel.appendChild(r1);

    const r2 = _row();
    r2.appendChild(_btn("Mover","mode_move", false));
    r2.appendChild(_btn("Rotar", "mode_rotate", false));
    r2.appendChild(_btn("Escalar","mode_scale", false));
    panel.appendChild(r2);

    
    const ttlCuts = _mk("div","ttl", "Cortes");
    ttlCuts.style.margin = "10px 0 6px";
    panel.appendChild(ttlCuts);

    panel.appendChild(_mk("div","sub", "El corte se aplica al modelo (acompaña al modelo al mover/rotar/escalar). Puedes apilar varios cortes."));

    const r3 = _row();
    r3.style.marginBottom ="8px";

    const sel = _mk("select","sel");
    sel.setAttribute("data-cut-axis", "");
    sel.innerHTML =
      '<option value="X">X</option>' +
      '<option value="Y">Y</option>' +
      '<option value="Z" selected>Z</option>';

    const inp = _mk("input", "inp");
    inp.type ="number";
    inp.step= "0.1";
    inp.value= "0";
    inp.setAttribute("data-cut-mm","");

    const mm= _mk("span","mm", "mm");

    r3.appendChild(sel);
    r3.appendChild(inp);
    r3.appendChild(mm);
    panel.appendChild(r3);

    const r4 =_row();
    r4.style.marginBottom = "10px";

    const bAdd= _btn("Añadir", "cut_add", true);
    bAdd.style.flex="1";
    bAdd.style.padding= "7px 10px";

    const bClr =_btn("Limpiar", "cut_clear",false);
    bClr.style.padding= "7px 10px";

    r4.appendChild(bAdd);
    r4.appendChild(bClr);
    panel.appendChild(r4);

    const cutsList= _mk("div","cuts");
    cutsList.setAttribute("data-cuts-list", "");
    panel.appendChild(cutsList);

    
    const ttlPrint= _mk("div","ttl", "Impresión");
    ttlPrint.style.margin = "10px 0 6px";
    panel.appendChild(ttlPrint);

    panel.appendChild(_mk("div", "sub", "Volumen de impresión: " + BUILD_X + "×" + BUILD_Y + "×" + BUILD_Z + " mm."));

    const r5= _row();
    r5.style.marginBottom ="2px";

    const bBuild = _btn("Mostrar volumen", "toggle_build",false);
    bBuild.style.flex = "1";
    bBuild.style.padding= "7px 10px";

    r5.appendChild(bBuild);
    panel.appendChild(r5);

    root.appendChild(panel);
  }

  container.appendChild(root);
  return { root: root, pill: pill,panel: panel };
}







  function _createBuildVolumeVisual(THREE) {
    if (!THREE) return null;

    var g =new THREE.Group();
    g.name= "tfg_build_volume";

    var boxGeom =new THREE.BoxGeometry(BUILD_X, BUILD_Y, BUILD_Z);

    var edges= new THREE.EdgesGeometry(boxGeom);

    var lines =new THREE.LineSegments(
      edges,
      new THREE.LineBasicMaterial({
        color: 0x111111,
        transparent: true,
        opacity: 0.65
      })
    );

    g.add(lines);


    var grid=new THREE.GridHelper(Math.max(BUILD_X, BUILD_Z), 22, 0x111111, 0x333333);

    try {
      grid.material.opacity =0.35;
      grid.material.transparent = true;
    } catch (_) { }

    grid.position.y= -BUILD_Y * 0.5;


    g.add(grid);


    var regla =new THREE.Group();
    regla.name= "tfg_regla_mm";

    var puntos =[];

    var y=-BUILD_Y * 0.5 + 1;

    var z= -BUILD_Z * 0.5 - 8;

    puntos.push(new THREE.Vector3(-BUILD_X * 0.5, y,z));
    puntos.push(new THREE.Vector3(BUILD_X * 0.5, y, z));



    for (var x = -BUILD_X * 0.5; x <= BUILD_X * 0.5; x += 10) {

      var largo =5;

      if (Math.round(x + BUILD_X *0.5) % 50 === 0) {
        largo =10;
      }

      puntos.push(new THREE.Vector3(x,y, z));
      puntos.push(new THREE.Vector3(x, y, z - largo));
    }
    var geomRegla =new THREE.BufferGeometry().setFromPoints(puntos);

    var lineaRegla =new THREE.LineSegments(
      geomRegla,
      new THREE.LineBasicMaterial({
        color: 0x111111,
        transparent: true,
        opacity: 0.85
      })
    );


    regla.add(lineaRegla);
    g.add(regla);

    g.position.set(0,0, 0);

    return g;
  }

  




  function _ajustarTamanoTransformControls(tfg) {

    if (!tfg || !tfg.tc || !tfg.camera || !tfg.mesh) return;
    var d =160;

    try {
      d = tfg.camera.position.distanceTo(tfg.mesh.position);
    } catch (e) {
      d = 160;
    }

    var s = 120 / Math.max(120, d);

    if (s < 0.22) s = 0.22;
    if (s > 0.75) s = 0.75;

    try {
      tfg.tc.setSize(s);
    } catch (e) { }
  }
  
  //marca de forma aproximada los vertices que quedan fuera del volumen de impresion
  function _getBuildBox3(THREE) {
    if (!THREE) return null;

    var min=new THREE.Vector3(-BUILD_X * 0.5, -BUILD_Y * 0.5, -BUILD_Z * 0.5);

    var max= new THREE.Vector3( BUILD_X * 0.5, BUILD_Y * 0.5,  BUILD_Z * 0.5);
    return new THREE.Box3(min,max);
  }




  function _ensureVertexColors(THREE, mesh,tfg) {
    if (!THREE || !mesh || !mesh.geometry) return false;

    var geom=mesh.geometry;

    if (!geom.attributes || !geom.attributes.position) return false;


    var pos= geom.attributes.position;

    var wantCount = pos.count;

    
    var col =geom.attributes.color;
    if (!col || col.count !== wantCount) {
      var arr = new Float32Array(wantCount * 3);
      
      var base=(tfg && tfg._baseVertexColor) ? tfg._baseVertexColor : { r: 0.75, g: 0.75, b: 0.75 };

      for (var i= 0; i < wantCount; i++) {

        var j =i * 3;
        arr[j + 0]=base.r;
        arr[j + 1]= base.g;
        arr[j + 2]=base.b;

      }

      geom.setAttribute("color",new THREE.BufferAttribute(arr,3));
      geom.attributes.color.needsUpdate =true;

    }

    
    var m= mesh.material;
    if (Array.isArray(m)) {
      for (var k =0; k < m.length; k++) {
        if (m[k]) m[k].vertexColors = true;
      }
      
    } else if (m) {
      m.vertexColors = true;
    }

    return true;

  }





  function _markOobDirty(tfg) {

    if (!tfg) return;

    tfg._oobDirty =true;

  }






//este es el que pinta todos los vertices

  function _updateOutOfBoundsVertexColors(THREE,mesh, tfg) {
    if (!THREE || !mesh || !mesh.geometry) return;

    if (!_ensureVertexColors(THREE,mesh,tfg)) return;

    var box= _getBuildBox3(THREE);

    if (!box) return;

    var geom= mesh.geometry;
    var pos=geom.attributes.position;
    var col= geom.attributes.color;
    if (!pos || !col) return;

    
    var eps= 0.05;

   
    var base =(tfg && tfg._baseVertexColor) ? tfg._baseVertexColor : { r: 0.75,g: 0.75, b: 0.75 };
    var rR=1.0, rG = 0.15, rB= 0.15;

    if (!tfg._tmpV3) tfg._tmpV3 =new THREE.Vector3();

    var v =tfg._tmpV3;


    mesh.updateMatrixWorld(true);

    var min =box.min,max=box.max;



    for (var i =0; i < pos.count; i++) {
      v.fromBufferAttribute(pos, i);


      v.applyMatrix4(mesh.matrixWorld);


      var outside =
        (v.x < (min.x - eps)) || (v.x > (max.x + eps)) ||
        (v.y < (min.y - eps)) || (v.y > (max.y + eps)) ||
        (v.z < (min.z - eps)) || (v.z > (max.z + eps));

      var j =i *3;
      if (outside) {
        col.array[j + 0]= rR;
        col.array[j + 1]=rG;
        col.array[j + 2]= rB;
      } else {
        col.array[j + 0]= base.r;
        col.array[j + 1] = base.g;
        col.array[j + 2]=base.b;
      }


    }

    col.needsUpdate= true;
  }



  //la idea es que no se actualice a cada momento, 80ms en este caso
  function _updateOutOfBoundsMaybe(THREE, tfg) {

    
    if (!tfg || !tfg._oobDirty || !tfg.mesh) return;
    var now =Date.now();
    if (tfg._oobLast && (now - tfg._oobLast) < 80) return;

    tfg._oobLast= now;
    tfg._oobDirty =false;

    _updateOutOfBoundsVertexColors(THREE, tfg.mesh,tfg);

  }





//esta es la encargada de renderizar la lista de cortes
function _renderCutsList(tfg) {

    if (!tfg || !tfg.overlay || !tfg.overlay.panel) return;
    const list = tfg.overlay.panel.querySelector("[data-cuts-list]");
    if (!list) return;

    list.innerHTML = "";

    const cuts= Array.isArray(tfg.state.cuts) ? tfg.state.cuts : [];
    if (cuts.length === 0) {

      const empty = document.createElement("div");
      empty.style.opacity= "0.65";
      empty.style.fontSize="12px";
      empty.textContent="Sin cortes.";
      list.appendChild(empty);
      return;

    }

    for (let i= 0; i < cuts.length; i++) {

      const c=cuts[i] || {};
      const row=document.createElement("div");
      row.style.display ="flex";
      row.style.alignItems= "center";
      row.style.justifyContent = "space-between";
      row.style.gap = "10px";
      row.style.padding ="6px 8px";
      row.style.border ="1px solid rgba(0,0,0,0.10)";
      row.style.borderRadius="10px";
      row.style.background="rgba(255,255,255,0.7)";

      const left =document.createElement("div");
      left.style.fontFamily= "ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, 'Liberation Mono', 'Courier New', monospace";
      left.style.fontSize ="12px";

      const lado = !!c.invert ? "lado B" : "lado A";

      if (c && c.type === "free") {
        left.textContent = "Libre (plano) | " + lado;
      } else {
        left.textContent=String(c.axis || "Z") + " = " + String(c.valueMm || 0) + " mm | " + lado;
      }

      const right = document.createElement("div");
      right.style.display= "flex";
      right.style.alignItems = "center";
      right.style.gap ="6px";

      const inv = document.createElement("button");
      inv.textContent ="Invertir";
      inv.title = "Cambiar lado conservado";
      inv.style.cursor ="pointer";
      inv.style.border = "1px solid rgba(0,0,0,0.15)";
      inv.style.background = "#fff";
      inv.style.borderRadius = "10px";
      inv.style.padding= "4px 8px";
      inv.setAttribute("data-act", "cut_invert");
      inv.setAttribute("data-cut-idx", String(i));

      const del= document.createElement("button");
      del.textContent = "✕";
      del.title ="Quitar";
      del.style.cursor= "pointer";
      del.style.border ="1px solid rgba(0,0,0,0.15)";
      del.style.background= "#fff";
      del.style.borderRadius="10px";
      del.style.padding ="4px 8px";
      del.setAttribute("data-act", "cut_del");
      del.setAttribute("data-cut-idx", String(i));

      right.appendChild(inv);
      right.appendChild(del);



      row.appendChild(left);
      row.appendChild(right);
      list.appendChild(row);
    }
  }



  
  function _wireEditorPanel(container, tfg) {

    if (!tfg || !tfg.overlay || !tfg.overlay.panel) return;

    const panel= tfg.overlay.panel;

    
    function _setCutFreeMode(on, why) {
      const next = !!on;
      if (!!tfg.cutFreeMode === next) return;

      tfg.cutFreeMode =next;

      if (!next) {
    
        try { if (tfg.controls) tfg.controls.enabled = true; } catch (_) { }

        try {
          if (tfg._cutLineEl && tfg._cutLineEl.parentNode) {
            tfg._cutLineEl.parentNode.removeChild(tfg._cutLineEl);
          }
        } catch (_) { }
        tfg._cutLineEl =null;
        tfg._cutLineInner= null;
      }

      

      try {
        if (tfg.overlay && tfg.overlay.pill) {
          tfg.overlay.pill.textContent = next
            ? "Corte libre: arrastra una línea | ESC cancela | WASD cámara | Ctrl+S guarda"
            : "Editor: Arrastra gizmo | WASD mueve cámara | Ctrl+S guarda";
        }
      } catch (_) { }

      _log(container, tfg, "INFO", next ? "Corte libre: ON" : ("Corte libre: OFF" + (why ? " (" + why + ")" : "")));
    }



    panel.addEventListener("click", function (ev) {
      const b = ev.target && ev.target.closest ? ev.target.closest("button") : null;
      if (!b) return;


      const act =b.getAttribute("data-act");
      if (!act) return;

      if (act === "undo") {
        _historyUndo(container, tfg);
        return;
      }

      if (act === "redo") {
        _historyRedo(container, tfg);
        return;
      }


      if (act === "cut_free_toggle") {
        _setCutFreeMode(!tfg.cutFreeMode, "botón");
        return;
      }


      if (act === "mode_move") {
        if (tfg.cutFreeMode) _setCutFreeMode(false, "cambio a mover");
        if (tfg.tc) tfg.tc.setMode("translate");
        _log(container, tfg, "INFO", "Modo: mover");
      }


      if (act === "mode_rotate") {
        if (tfg.cutFreeMode) _setCutFreeMode(false, "cambio a rotar");
        if (tfg.tc) tfg.tc.setMode("rotate");
        _log(container, tfg, "INFO", "Modo: rotar");
      }


      if (act === "mode_scale") {
        if (tfg.cutFreeMode) _setCutFreeMode(false, "cambio a escalar");
        if (tfg.tc) tfg.tc.setMode("scale");
        _log(container, tfg, "INFO","Modo: escalar (uniforme)");
      }


      if (act === "cut_add") {

        const sel = panel.querySelector("[data-cut-axis]");

        const inp = panel.querySelector("[data-cut-mm]");

        const axis = sel ? String(sel.value || "Z") : "Z";


        const mm= inp ? Number(inp.value || 0) : 0;
        window.tfgEditor3d.addCut(container, axis,mm);

      }

      if (act === "cut_clear") {
        window.tfgEditor3d.clearCuts(container);
      }

      if (act === "cut_invert") {

        const idx = Number(b.getAttribute("data-cut-idx"));
        window.tfgEditor3d.toggleCutInvert(container, idx);
        return;

      }


      if (act === "cut_del") {

        const idx =Number(b.getAttribute("data-cut-idx"));

        window.tfgEditor3d.removeCut(container, idx);
      }



      if (act === "toggle_build") {
        if (tfg && tfg.buildVis) {

          var next = !tfg.buildVis.visible;

          tfg.buildVis.visible= next;

          try { b.textContent =next ? "Ocultar volumen" : "Mostrar volumen"; } catch (_) { }
          _log(container, tfg, "INFO", next ? "Volumen de impresión: ON" : "Volumen de impresión: OFF");
        }
      }
    });
  }




  
  function _wireFreeCut(container, tfg) {
    if (!container || !tfg || !tfg.renderer || !tfg.THREE) return;

    const el =tfg.renderer.domElement;
    const THREE= tfg.THREE;

    let dragging =false;
    let x0 = 0,y0 = 0, x1 = 0, y1= 0;


    function ensureLine() {
      if (tfg._cutLineEl) return tfg._cutLineEl;


      const d = document.createElement("div");
      d.style.position= "absolute";
      d.style.left ="0px";
      d.style.top="0px";
      d.style.width= "0px";
      d.style.height ="0px";
      d.style.pointerEvents= "none";
      d.style.zIndex ="50";



      const line=document.createElement("div");
      line.style.position= "absolute";
      line.style.left ="0px";
      line.style.top="0px";
      line.style.height="2px";
      line.style.background= "rgba(30, 90, 255, 0.85)";
      line.style.borderRadius = "999px";
      line.style.boxShadow= "0 0 0 1px rgba(255,255,255,0.55)";
      d.appendChild(line);


      container.appendChild(d);


      tfg._cutLineEl=d;
      tfg._cutLineInner=line;

      return d;
    }



    function hideLine() {
      try {
        if (tfg._cutLineEl && tfg._cutLineEl.parentNode) tfg._cutLineEl.parentNode.removeChild(tfg._cutLineEl);
      } catch (_) { }

      tfg._cutLineEl =null;

      tfg._cutLineInner= null;
    }





    function updateLine() {

      if (!tfg._cutLineEl || !tfg._cutLineInner) return;

      const dx =x1 -x0;
      const dy= y1- y0;
      const len =Math.sqrt(dx *dx +dy * dy);

      tfg._cutLineEl.style.left= "0px";
      tfg._cutLineEl.style.top ="0px";
      tfg._cutLineInner.style.left =x0 + "px";
      tfg._cutLineInner.style.top= y0 + "px";
      tfg._cutLineInner.style.width=Math.max(2, len) + "px";



      const ang =Math.atan2(dy, dx);
      tfg._cutLineInner.style.transformOrigin= "0 50%";

      tfg._cutLineInner.style.transform= "rotate(" + ang + "rad)";

    }

    function toLocalPlaneFromScreenLine() {
      if (!tfg.camera || !tfg.controls || !tfg.mesh) return null;

      const rect= el.getBoundingClientRect();

      const w =rect.width || 1;

      const h= rect.height || 1;

      const nx0= (x0 / w) * 2 -1;
      const ny0 =-((y0 / h) * 2- 1);
      const nx1= (x1 / w) * 2 - 1;
      const ny1 = -((y1 / h) *2 - 1);

      const cam =tfg.camera;
      const ctr= tfg.controls;

      const viewDir= new THREE.Vector3();

      cam.getWorldDirection(viewDir).normalize();

      const target =ctr.target ? ctr.target.clone() : new THREE.Vector3(0, 0,0);

      const screenPlane=new THREE.Plane().setFromNormalAndCoplanarPoint(viewDir,target);

      
      const ray0 =new THREE.Raycaster();
      const ray1 = new THREE.Raycaster();

      ray0.setFromCamera(new THREE.Vector2(nx0, ny0),cam);

      ray1.setFromCamera(new THREE.Vector2(nx1,ny1), cam);

      const p0= new THREE.Vector3();
      const p1w =new THREE.Vector3();

      const ok0 = ray0.ray.intersectPlane(screenPlane, p0);

      const ok1=ray1.ray.intersectPlane(screenPlane,p1w);

      if (!ok0 || !ok1) return null;

      const d= p1w.clone().sub(p0);
      if (d.lengthSq() < 1e-8) return null;

      let n =viewDir.clone().cross(d).normalize();
      if (!isFinite(n.x) || !isFinite(n.y) || !isFinite(n.z) || n.lengthSq() < 1e-8) return null;

      const mid = p0.clone().add(p1w).multiplyScalar(0.5);


      const worldPlane=new THREE.Plane().setFromNormalAndCoplanarPoint(n,mid);

      

      const inv=tfg.mesh.matrixWorld.clone().invert();

      const localPlane = worldPlane.clone().applyMatrix4(inv);

      return localPlane;
    }




    // el guardado rápido pero solo editor, vadin escucha  a __tfg_cmd
    function onDown(ev) {
      if (!tfg || !tfg.running || tfg.readOnly) return;
      if (!tfg.cutFreeMode) return;

      dragging =true;

      
      const rect =el.getBoundingClientRect();


      x0= (ev.clientX- rect.left);

      y0 =(ev.clientY - rect.top);
      x1 = x0; y1 = y0;

      ensureLine();
      updateLine();

      
      
      try { if (tfg.controls) tfg.controls.enabled =false; } catch (_) { }

      try { ev.preventDefault(); } catch (_) { }

      try { ev.stopPropagation(); } catch (_) { }
    }

    function onMove(ev) {
      if (!dragging) return;
      if (!tfg.cutFreeMode) return;

      const rect = el.getBoundingClientRect();
      x1 =(ev.clientX - rect.left);
      y1=(ev.clientY - rect.top);

      updateLine();

      try { ev.preventDefault(); } catch (_) { }
      try { ev.stopPropagation(); } catch (_) { }
    }



//aqui sueltas el raton, cierro el corte libre, luego calculo el plano a partir de la linea y lo guardo en el state

    function onUp(ev) {

      if (!dragging) return;
      dragging = false;

      try { if (tfg.controls) tfg.controls.enabled =true; } catch (_) { }

      if (!tfg.cutFreeMode) { hideLine(); return; }

      //genera plano de corte local
      const lp = toLocalPlaneFromScreenLine();
      hideLine();

      if (!lp) {
        _log(container, tfg, "WARN", "Corte libre: no se pudo calcular el plano (línea demasiado pequeña o cámara rara)");
        return;
      }

      // guarda en state (local coords)
      if (!Array.isArray(tfg.state.cuts)) tfg.state.cuts= [];

      tfg.state.cuts.push({
        type: "free",
        normal: [lp.normal.x, lp.normal.y,lp.normal.z],
        constant: lp.constant,
        invert: false
      });

      _renderCutsList(tfg);
      _emitState(container, tfg,"cut_free_add");
      _log(container, tfg, "INFO", "Corte libre añadido");
    }

    
    el.addEventListener("pointerdown", onDown,{ passive: false });

    el.addEventListener("pointermove", onMove, { passive: false });


    window.addEventListener("pointerup", onUp,{ passive: false });

    tfg._unwireFreeCut=function () {
      try { el.removeEventListener("pointerdown", onDown); } catch (_) { }
      try { el.removeEventListener("pointermove",onMove); } catch (_) { }
      try { window.removeEventListener("pointerup", onUp); } catch (_) { }
      hideLine();
    };
  }





//esta es para los atajos (Ctrl+S, Ctrl+Z/Y, ESC) y registro de teclas para moverme con WASD
  function _attachKeyboard(container, tfg) {
    container.tabIndex =0;

    const keys= {};

    tfg._keys=keys;

    function onDown(e) {
      if (!tfg || !tfg.running) return;

      //Ctrl+S-> save pero solo en editor
      if (!tfg.readOnly) {
        if ((e.ctrlKey || e.metaKey) && (e.key === "s" || e.key === "S")) {
          try { e.preventDefault(); } catch (_) { }
          const st = window.tfgEditor3d.getState(container);
          _emit(container, "__tfg_cmd",{ cmd: "save",state: st });
          _emitState(container, tfg, "save");
          _log(container,tfg,"INFO", "Ctrl+S -> save");
          return;
        }
      }

      //Escape para cancelar el modo de corte libre
      if (!tfg.readOnly && e.key ==="Escape") {
        if (tfg.cutFreeMode) {
          tfg.cutFreeMode = false;
          try {
            if (tfg._cutLineEl && tfg._cutLineEl.parentNode) tfg._cutLineEl.parentNode.removeChild(tfg._cutLineEl);
          } catch (_) { }
          _log(container, tfg,"INFO","Corte libre: OFF (ESC)");
          try {
            if (tfg.overlay && tfg.overlay.pill) {
              tfg.overlay.pill.textContent ="Editor: Arrastra gizmo | WASD mueve cámara | Ctrl+S guarda";
            }
          } catch (_) { }
          return;
        }
      }



      // Ctrl+Z / Ctrl+Y
      if (!tfg.readOnly) {
        if ((e.ctrlKey || e.metaKey) && (e.key === "z" || e.key === "Z")) {
          try { e.preventDefault(); } catch (_) { }
          // Ctrl+Shift+Z
          if (e.shiftKey) _historyRedo(container,tfg);
          else _historyUndo(container, tfg);
          return;
        }

        if ((e.ctrlKey || e.metaKey) && (e.key === "y" || e.key === "Y")) {
          try { e.preventDefault(); } catch (_) { }
          _historyRedo(container,tfg);
          return;
        }
      }

      keys[e.code]=true;
    }

    function onUp(e) {
      keys[e.code] =false;
    }

    function onPointerDown() {
      try { container.focus({ preventScroll: true }); } catch (_) { }
    }

    container.addEventListener("keydown",onDown);

    container.addEventListener("keyup", onUp);


    container.addEventListener("pointerdown",onPointerDown);

    tfg._unwireKeys = function () {
      try { container.removeEventListener("keydown", onDown); } catch (_) { }
      try { container.removeEventListener("keyup",onUp); } catch (_) { }
      try { container.removeEventListener("pointerdown", onPointerDown); } catch (_) { }
    };
  }






  function _stepWASD(tfg, dt) {
    if (!tfg || !tfg.controls || !tfg.camera || !tfg._keys) return;

    const keys =tfg._keys;


    const moving=
      keys["KeyW"] || keys["KeyA"] || keys["KeyS"] || keys["KeyD"] ||
      keys["ArrowUp"] || keys["ArrowLeft"] || keys["ArrowDown"] || keys["ArrowRight"];


    if (!moving) return;



    const fast=keys["ShiftLeft"] || keys["ShiftRight"];

    const slow =keys["ControlLeft"] || keys["ControlRight"];


    let speed= 80;           
    if (fast) speed *=3.0;
    if (slow) speed *=0.35;

    const step =speed * dt;


    const THREE= tfg.THREE;


    const cam =tfg.camera;

    const ctr = tfg.controls;


    const forward=new THREE.Vector3();

    cam.getWorldDirection(forward);

    
    forward.y =0;
    forward.normalize();

    const right=new THREE.Vector3();

    right.crossVectors(forward, new THREE.Vector3(0,1, 0)).normalize();

    const dir=new THREE.Vector3();


    if (keys["KeyW"] || keys["ArrowUp"]) dir.add(forward);
    if (keys["KeyS"] || keys["ArrowDown"]) dir.add(forward.clone().multiplyScalar(-1));
    if (keys["KeyD"] || keys["ArrowRight"]) dir.add(right);
    if (keys["KeyA"] || keys["ArrowLeft"]) dir.add(right.clone().multiplyScalar(-1));


    if (dir.lengthSq() < 1e-6) return;
    dir.normalize();


    const move=dir.multiplyScalar(step);


    cam.position.add(move);
    ctr.target.add(move);
  }





  //esta convierte los cortes guardados en local a planos en mundo para el clipping real del material
  function _buildWorldClippingPlanes(THREE,mesh, cuts) {
    if (!mesh) return [];

    const out =[];

    if (!Array.isArray(cuts)) return out;

    for (let i =0; i < cuts.length; i++) {
      const c= cuts[i] || {};

      let localPlane =null;
      
      if (c.type === "free" && Array.isArray(c.normal) && c.normal.length >=3) {
        const nx=Number(c.normal[0]);
        const ny= Number(c.normal[1]);
        const nz=Number(c.normal[2]);
        const cc=Number(c.constant);

        if (isFinite(nx) && isFinite(ny) && isFinite(nz) && isFinite(cc)) {

          const n =new THREE.Vector3(nx,ny, nz);
          if (n.lengthSq() > 1e-12) {
            n.normalize();
            localPlane = new THREE.Plane(n, cc);
          }

        }
      }

      
      if (!localPlane) {

        const axis =(c.axis === "X" || c.axis === "Y" || c.axis === "Z") ? c.axis : "Z";
        const valueMm=Number(c.valueMm || 0);
        localPlane= _makeLocalPlane(THREE, axis, valueMm);

      }
      localPlane = _maybeInvertPlane(localPlane, !!c.invert);
      const worldPlane =localPlane.clone();

      
      try { worldPlane.applyMatrix4(mesh.matrixWorld); } catch (e) {}

      out.push(worldPlane);


    }

    return out;


  }











  //desmonta el visor/editor para el loop, quita listeners y destruye renderer/escena para no filtrar memoria
  window.tfgEditor3d.dispose =function (container) {


    if (!container) return;
    const tfg =container.__tfg;
    if (!tfg) return;

    tfg.running= false;



    try { if (tfg._unwireKeys) tfg._unwireKeys(); } catch (e) { }
    try { if (tfg._unwireFreeCut) tfg._unwireFreeCut(); } catch (e) { }
    try {

      if (tfg.renderer && tfg.renderer.domElement && tfg.renderer.domElement.parentNode) {
        tfg.renderer.domElement.parentNode.removeChild(tfg.renderer.domElement);
      }

    } catch (e) { }



    try { if (tfg.renderer) tfg.renderer.dispose(); } catch (e) { }
    try { if (tfg.scene) tfg.scene.clear(); } catch (e) { }

    container.__tfg =null;
  };






//devuelve el state actual en JSON
  window.tfgEditor3d.getState =function (container) {

    if (!container || !container.__tfg || !container.__tfg.state) return "";

    const tfg= container.__tfg;



    try {

      if (tfg.baseSize) {
        tfg.state.baseSize= {
          x: Number(tfg.baseSize.x || 0),
          y: Number(tfg.baseSize.y || 0),
          z: Number(tfg.baseSize.z || 0)
        };
      }

      if (tfg.effectiveBaseSize) {
        tfg.state.effectiveBaseSize = {
          x: Number(tfg.effectiveBaseSize.x || 0),
          y: Number(tfg.effectiveBaseSize.y || 0),
          z: Number(tfg.effectiveBaseSize.z || 0)
        };
      } else {

        tfg.state.effectiveBaseSize =null;

      }

      return JSON.stringify(tfg.state);

    } catch (e) {
      return "";
    }

    
  };



//xarga un state y lo aplica al mesh, re-calcula limites por volumen y actualiza el estado
  window.tfgEditor3d.setState = function (container, stateJson) {

    if (!container || !container.__tfg) return;

    const tfg =container.__tfg;

    const st= _safeParse(stateJson) || _defaultState();

    
    if (!st.transform) st.transform = _defaultState().transform;
    if (!Array.isArray(st.cuts)) st.cuts = [];
    for (let i = 0; i < st.cuts.length; i++) {
      if (typeof st.cuts[i].invert === "undefined") {
        st.cuts[i].invert = false;
      }
    }

    tfg.state =st;


    if (tfg.mesh) {
      _applyStateToMesh(tfg.THREE, tfg.mesh, tfg.state);
    }

  
    _refreshEffectiveBaseSize(tfg);

    _enforceScaleBuildLimit(container, tfg,"set_state");

    _renderCutsList(tfg);

    _updateDebugSizeBox(container,tfg);
    _emitState(container,tfg, "set_state");
  };





  
  window.tfgEditor3d.addCut=function (container, axis, valueMm) {
    if (!container || !container.__tfg) return;

    const tfg=container.__tfg;


    if (tfg.readOnly) return;

    if (!Array.isArray(tfg.state.cuts)) tfg.state.cuts = [];

    const a =(axis === "X" || axis === "Y" || axis === "Z") ? axis : "Z";
    const v=Number(valueMm || 0);

    tfg.state.cuts.push({type: "axis",axis: a,valueMm: v,invert: false });

    _refreshEffectiveBaseSize(tfg);

    _enforceScaleBuildLimit(container,tfg, "cut_add");

    _renderCutsList(tfg);
    _updateDebugSizeBox(container,tfg);
    _emitState(container, tfg,"cut_add");
  };


  window.tfgEditor3d.toggleCutInvert = function (container, idx) {
    if (!container || !container.__tfg) return;

    const tfg = container.__tfg;

    if (tfg.readOnly) return;

    if (!Array.isArray(tfg.state.cuts)) tfg.state.cuts = [];

    const i = Number(idx);
    if (!isFinite(i) || i < 0 || i >= tfg.state.cuts.length) return;

    const c = tfg.state.cuts[i] || {};
    c.invert = !c.invert;
    tfg.state.cuts[i] = c;

    _refreshEffectiveBaseSize(tfg);

    _enforceScaleBuildLimit(container, tfg, "cut_invert");

    _renderCutsList(tfg);
    _updateDebugSizeBox(container, tfg);
    _emitState(container, tfg, "cut_invert");
  };








  window.tfgEditor3d.removeCut =function (container,idx) {
    if (!container || !container.__tfg) return;
    const tfg= container.__tfg;
    if (tfg.readOnly) return;

    if (!Array.isArray(tfg.state.cuts)) tfg.state.cuts =[];
    const i=Number(idx);
    if (!isFinite(i) || i < 0 || i >= tfg.state.cuts.length) return;

    tfg.state.cuts.splice(i,1);

    _refreshEffectiveBaseSize(tfg);

    _enforceScaleBuildLimit(container,tfg, "cut_del");

    _renderCutsList(tfg);
    _updateDebugSizeBox(container,tfg);
    _emitState(container, tfg,"cut_del");
  };






  window.tfgEditor3d.clearCuts = function (container) {
    if (!container || !container.__tfg) return;
    const tfg = container.__tfg;
    if (tfg.readOnly) return;

    tfg.state.cuts=[];

    _refreshEffectiveBaseSize(tfg);



    _enforceScaleBuildLimit(container,tfg, "cut_clear");

    _renderCutsList(tfg);
    _updateDebugSizeBox(container,tfg);
    _emitState(container,tfg, "cut_clear");
  };



  window.tfgEditor3d.undo =function (container) {
    if (!container || !container.__tfg) return;

    const tfg = container.__tfg;

    if (tfg.readOnly) return;
    _historyUndo(container,tfg);


  };





  window.tfgEditor3d.redo =function (container) {

    if (!container || !container.__tfg) return;
    const tfg=container.__tfg;
    if (tfg.readOnly) return;
    _historyRedo(container, tfg);


  };






//reconstruye los planos visuales  que enseñan dónde están los cortes, los que son semi transparentes

  window.tfgEditor3d._rebuildCutVisuals =function (container) {


    if (!container || !container.__tfg) return;

    const tfg =container.__tfg;
    if (!tfg || !tfg.cutVis || !tfg.THREE) return;

    
    try {

      while (tfg.cutVis.children.length > 0) {
        const ch= tfg.cutVis.children.pop();
        if (ch && ch.geometry) ch.geometry.dispose();
        if (ch && ch.material) ch.material.dispose();
      }

    } catch (e) {}

    const cuts =(tfg.state && Array.isArray(tfg.state.cuts)) ? tfg.state.cuts : [];
    if (cuts.length === 0) return;

    const THREE= tfg.THREE;

    const size=Number(tfg.cutVisSize || 120);

    function colorForAxis(axis) {
      if (axis === "X") return 0xff4d4d; //rojoo
      if (axis === "Y") return 0x4dff7a; // verde
      return 0x4da3ff; //azul
    }

    for (let i =0; i < cuts.length; i++) {
      const c=cuts[i] || {};

      const isFree =(c && c.type === "free");
      const axis= (c.axis === "X" || c.axis === "Y" || c.axis === "Z") ? c.axis : "Z";
      const valueMm =Number(c.valueMm || 0);

      const geo =new THREE.PlaneGeometry(size,size);
      const mat=new THREE.MeshBasicMaterial({
        color: (isFree ? 0xa64dff : colorForAxis(axis)),
        transparent: true,
        opacity: 0.18,
        side: THREE.DoubleSide,
        depthWrite: false
      });

      // esto es para evitar el z-fighting con el modelo
      mat.polygonOffset =true;
      mat.polygonOffsetFactor =-1;
      mat.polygonOffsetUnits= -1;

      const planeMesh =new THREE.Mesh(geo,mat);

      planeMesh.renderOrder= 20;



      if (isFree && Array.isArray(c.normal) && c.normal.length >= 3 && isFinite(Number(c.constant))) {
        const nx =Number(c.normal[0]),ny = Number(c.normal[1]), nz =Number(c.normal[2]);
        const cc= Number(c.constant);
        const n = new THREE.Vector3(nx,ny,nz);
        if (n.lengthSq() > 1e-12) {


          n.normalize();

          
          const q =new THREE.Quaternion().setFromUnitVectors(new THREE.Vector3(0, 0,1),n);

          planeMesh.quaternion.copy(q);

          
          const p= n.clone().multiplyScalar(-cc);

          planeMesh.position.copy(p);
        }
      } else if (axis === "X") {
        planeMesh.rotation.y= -Math.PI / 2;
        planeMesh.position.x = valueMm;
      } else if (axis === "Y") {
        planeMesh.rotation.x =Math.PI / 2;
        planeMesh.position.y= valueMm;
      } else {
        planeMesh.position.z= valueMm;
      }




      tfg.cutVis.add(planeMesh);

    }
  };













//esta es el punto de entrada,basicamente monta el three.js, carga el STL,aplica el state inicial y arranca el render loop

  window.tfgEditor3d.init= async function (container, stlUrl,stateJson, debugEnabled,readOnly) {
    if (!container) return;

    window.tfgEditor3d.dispose(container);

    const { THREE,OrbitControls, STLLoader,TransformControls } =await cargarThree();


    container.innerHTML= "";
    container.style.position = "relative";
    container.style.userSelect = "none";
    container.style.outline= "none";
    container.style.background ="radial-gradient(1200px 600px at 15% 10%,#ffffff 0%, #f3f5f7 45%,#eef1f4 100%)";

    const scene =new THREE.Scene();

    const camera= new THREE.PerspectiveCamera(60, 1,0.1, 100000);


    camera.position.set(80, 60,80);

    const renderer= new THREE.WebGLRenderer({ antialias: true, alpha: true });

    renderer.setPixelRatio(window.devicePixelRatio || 1);
    renderer.localClippingEnabled =true;

    renderer.outputColorSpace= THREE.SRGBColorSpace;

    container.appendChild(renderer.domElement);

    const controls =new OrbitControls(camera, renderer.domElement);

    controls.enableDamping = true;

    controls.dampingFactor= 0.08;

   
    scene.add(new THREE.AmbientLight(0xffffff, 0.65));

    const dir =new THREE.DirectionalLight(0xffffff,0.95);
    dir.position.set(120, 200,150);

    scene.add(dir);





   
    const grid= new THREE.GridHelper(200,20);
    grid.material.opacity =0.18;
    grid.material.transparent=true;
    scene.add(grid);





    const axes= new THREE.AxesHelper(60);
    axes.material.opacity= 0.55;
    axes.material.transparent =true;
    scene.add(axes);



    const isReadOnly= !!readOnly;

    const overlay=_createOverlay(container,!isReadOnly);




    const tfg= {
      THREE: THREE,
      scene: scene,
      camera: camera,
      renderer: renderer,
      controls: controls,
      tc: null,
      mesh: null,
      debug: !!debugEnabled,
      readOnly: isReadOnly,
      running: true,
      state: _defaultState(),
      overlay: overlay
    };



    container.__tfg= tfg;

    _historyInit(tfg);

    _attachKeyboard(container,tfg);
    if (!isReadOnly) {
      _wireEditorPanel(container, tfg);
      _wireFreeCut(container,tfg);
    }





    //parte dek resize
    function _size() {
      const w= container.clientWidth || 400;
      const h = container.clientHeight || 300;
      renderer.setSize(w, h,false);
      camera.aspect= w / h;
      camera.updateProjectionMatrix();
    }



    const ro =new ResizeObserver(function () { _size(); });
    try { ro.observe(container); } catch (e) {}
    tfg._ro= ro;






    // cargo el stl cacheado
    let geometry =null;
    try {
      const cachedGeom=await _loadStlCached(STLLoader, stlUrl);
      geometry =cachedGeom.clone();
    } catch (e) {
      _log(container, tfg, "ERROR", "No se pudo cargar STL", String(e && e.message ? e.message : e));
      return;
    }





    geometry.computeVertexNormals();


    
    geometry.computeBoundingBox();
    const bb= geometry.boundingBox;
    const cx= (bb.min.x + bb.max.x) *0.5;
    const cy =(bb.min.y + bb.max.y) * 0.5;
    const cz = (bb.min.z + bb.max.z)* 0.5;
    geometry.translate(-cx, -cy,-cz);






    //para limitar la escala
    geometry.computeBoundingBox();
    const baseSize= new THREE.Vector3();
    try { geometry.boundingBox.getSize(baseSize); } catch (e) { }
    const mat =new THREE.MeshStandardMaterial({
      color: 0x8ea3b4,
      metalness: 0.08,
      roughness: 0.55,
      side: THREE.DoubleSide,
      clippingPlanes: []
    });




    const mesh= new THREE.Mesh(geometry, mat);
    scene.add(mesh);
    tfg.mesh =mesh;
    tfg.baseSize=baseSize;





    
    const cutVis =new THREE.Group();
    cutVis.name="tfg_cut_visuals";
    mesh.add(cutVis);
    tfg.cutVis = cutVis;


    
    var buildVis= _createBuildVolumeVisual(THREE);

    if (buildVis) {
      buildVis.visible= false;
      scene.add(buildVis);
      tfg.buildVis = buildVis;
    }


    
    if (!isReadOnly) {
      const tc=new TransformControls(camera,renderer.domElement);
      tc.setSize(0.6);
      tc.attach(mesh);

      
      tc.setMode("rotate");

      tc.addEventListener("dragging-changed",function (ev) {
        const v = !!(ev && ev.value);
        controls.enabled= !v;
        if (!v) {
          _readMeshToState(THREE, mesh, tfg.state);
          _markOobDirty(tfg);
          _emitState(container, tfg,"drag_end");
        }
      });




      tc.addEventListener("objectChange", function () {

        var sx= Number(mesh.scale.x || 1);
        var sy=Number(mesh.scale.y || 1);
        var sz= Number(mesh.scale.z || 1);

        
        var prod= Math.abs(sx * sy* sz);
        var s = Math.cbrt(prod);
        if (!isFinite(s) || s <= 0) s =1.0;
        s = _clamp(s, 0.01,100000);

        
        var _limBase= _getLimitBaseSize(tfg);
        var s2 = (_limBase) ? _clampScaleToBuildVolumeFast(_limBase, s) : _clampScaleToBuildVolume(THREE, mesh, s);
        if (s2 !== s) {
          _log(container, tfg,"WARN", "Escala limitada por volumen de impresión", {
            desired: s,
            clamped: s2,
            build: { x: BUILD_X,y: BUILD_Y, z: BUILD_Z }
          });
          s =s2;
        }




        mesh.scale.set(s,s, s);



        
        if (tfg && tfg.state && tfg.state.transform) {
          tfg.state.transform.scale= s;
        }


        _readMeshToState(THREE,mesh, tfg.state);
        _emitState(container, tfg,"drag");
      });

      scene.add(tc);
      tfg.tc =tc;



    }

    //Estado inicial
    const parsed =_safeParse(stateJson);
    tfg.state = parsed || _defaultState();
    if (!tfg.state.transform) tfg.state.transform= _defaultState().transform;
    if (!Array.isArray(tfg.state.cuts)) tfg.state.cuts=[];

    _applyStateToMesh(THREE, mesh, tfg.state);

    //colorea en rojo lo que quede fuera del volumen
    _markOobDirty(tfg);
    _updateOutOfBoundsMaybe(THREE, tfg);


    // En este punto ya tengo el estado aplicado
    //el limite por volumen de impresión:sin cortes => usa tfg.baseSize y con cortes => usa un tamaño efectivo (bbox aproximado de lo que queda visible)
  
    _refreshEffectiveBaseSize(tfg);
    _enforceScaleBuildLimit(container,tfg, "init_load");

    _renderCutsList(tfg);
    _updateDebugSizeBox(container,tfg);



    // encuadre de cámara según tamaño
    geometry.computeBoundingSphere();
    const r = geometry.boundingSphere ? geometry.boundingSphere.radius : 60;
    const dist = Math.max(80,r * 2.6);

    // tamaño del plano visual, que sea algo mas que el modelo
    tfg.cutVisSize = Math.max(80, r * 2.4);

    camera.position.set(dist, dist * 0.7,dist);
    controls.target.set(0,0, 0);
    controls.update();

    _size();
    _emitState(container, tfg, "init");

    // el loopp
    let last =performance.now();

    function animate() {
      if (!tfg.running) return;

      const now= performance.now();


      const dt = Math.min(0.05,(now - last) /1000.0);

  
      last =now;

      _stepWASD(tfg,dt);

      // clipping planes pero solo el modelo, no la rejilla
      const planes =_buildWorldClippingPlanes(THREE, mesh, tfg.state.cuts);
      if (mesh && mesh.material) {
        mesh.material.clippingPlanes= planes;
      }

      // visual de planos de corte
      if (!tfg.readOnly) {
        const sig= JSON.stringify(tfg.state.cuts || []);
        if (tfg._cutsSig !== sig) {
          tfg._cutsSig=sig;
          window.tfgEditor3d._rebuildCutVisuals(container);

          // Recalcula tamaño efectivo y reclamp si al cambiar cortes el modelo ya no cabe
          _refreshEffectiveBaseSize(tfg);
          _enforceScaleBuildLimit(container, tfg, "cuts_changed");
          _markOobDirty(tfg);
        }
      }

      controls.update();

      _ajustarTamanoTransformControls(tfg);

      _updateOutOfBoundsMaybe(THREE,tfg);
      _updateDebugSizeBox(container,tfg);

      renderer.render(scene,camera);

      requestAnimationFrame(animate);
    }

    requestAnimationFrame(animate);

    _log(container, tfg, "INFO","Init OK", { readOnly: isReadOnly,stlUrl: stlUrl });
  };
})();
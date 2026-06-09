import bpy
import sys
import os
import json
import math
import bmesh
from mathutils import Vector

argv = sys.argv

argv = argv[argv.index("--") + 1:]

stl_in =argv[0]

stl_out = argv[1]
json_path = argv[2]

if not os.path.exists(stl_in):
    raise Exception("No existe STL de entrada: " + stl_in)
if not os.path.exists(json_path):
    raise Exception("No existe JSON de entrada: " + json_path)

with open(json_path, "r",encoding="utf-8") as f:
    cfg = json.load(f)

print("=== apply_json_to_stl_for_volume.py ===")
print("stl_in:", stl_in)
print("stl_out:",stl_out)
print("json_path:", json_path)


bpy.ops.wm.read_factory_settings(use_empty=True)

try:
    bpy.ops.wm.stl_import(filepath=stl_in)
    print("Import STL ok")
except Exception as ex1:
    print("Primer import falló:",ex1)
    try:
        bpy.ops.preferences.addon_enable(module="io_mesh_stl")
    except Exception as ex2:
        print("No pude habilitar io_mesh_stl:", ex2)
    bpy.ops.import_mesh.stl(filepath=stl_in)
    print("Import STL ok con el otro método")

obj= None
for o in bpy.context.scene.objects:
    if o.type == 'MESH':
        obj = o
        break



if obj is None:
    raise Exception("No se encontró mesh tras importar STL")

for o in bpy.context.scene.objects:
    o.select_set(False)

bpy.context.view_layer.objects.active = obj
obj.select_set(True)

print("Objeto importado:",obj.name)

try:
    bpy.ops.object.origin_set(type='ORIGIN_GEOMETRY',center='BOUNDS')
except Exception as ex:
    print("origin_set falló:", ex)

transform = cfg.get("transform", {}) if isinstance(cfg, dict) else {}

scale = float(transform.get("scale", 1.0))

rotX = float(transform.get("rotX", 0.0))

rotY = float(transform.get("rotY",0.0))
rotZ = float(transform.get("rotZ", 0.0))
pos = transform.get("pos", [0.0,0.0, 0.0])


if not isinstance(pos, list) or len(pos) != 3:
    pos = [0.0, 0.0,0.0]

print("Transform:", scale,rotX, rotY, rotZ,pos)

def contar_caras(objeto):
    if objeto is None or objeto.data is None:
        return 0
    return len(objeto.data.polygons)

def snapshot_mesh(objeto):
    verts= [v.co.copy() for v in objeto.data.vertices]

    faces =[]
    for p in objeto.data.polygons:
        faces.append(tuple(p.vertices))
    return verts,faces

def restore_mesh(objeto,snap):


    verts, faces =snap
    me = objeto.data
    bm =bmesh.new()

    for co in verts:
        bm.verts.new(co)


    bm.verts.ensure_lookup_table()

    for face_idx in faces:
        try:
            bm.faces.new([bm.verts[i] for i in face_idx])
        except Exception:
            pass

    bm.normal_update()
    bm.to_mesh(me)
    bm.free()
    me.update()

def aplicar_transform(objeto):
    objeto.scale = (scale, scale, scale)
    objeto.rotation_euler = (
        math.radians(rotX),
        math.radians(rotY),
        math.radians(rotZ)
    )
    objeto.location = (float(pos[0]), float(pos[1]), float(pos[2]))

    bpy.context.view_layer.objects.active = objeto
    objeto.select_set(True)
    bpy.context.view_layer.update()
    bpy.ops.object.transform_apply(location=True, rotation=True, scale=True)

def cerrar_agujeros_para_volumen(objeto, etiqueta):
    me = objeto.data
    bm = bmesh.new()
    bm.from_mesh(me)

    try:
        bmesh.ops.remove_doubles(bm, verts=bm.verts, dist=0.0001)
    except Exception:
        pass

    bm.verts.ensure_lookup_table()
    bm.edges.ensure_lookup_table()
    bm.faces.ensure_lookup_table()

    boundary_edges = [e for e in bm.edges if e.is_boundary]
    print("Bordes abiertos antes de cerrar", etiqueta + ":", len(boundary_edges))

    if boundary_edges:
        try:
            bmesh.ops.holes_fill(
                bm,
                edges=boundary_edges,
                sides=0
            )
        except Exception as ex:
            print("holes_fill falló", etiqueta + ":", ex)

    try:
        bmesh.ops.triangulate(bm, faces=bm.faces[:])
    except Exception as ex:
        print("triangulate en cierre falló", etiqueta + ":", ex)

    try:
        bmesh.ops.recalc_face_normals(bm, faces=bm.faces[:])
    except Exception as ex:
        print("recalc_face_normals en cierre falló", etiqueta + ":", ex)

    bm.normal_update()
    bm.to_mesh(me)
    bm.free()
    me.update()

    bm2 = bmesh.new()
    bm2.from_mesh(me)
    abiertos_despues = len([e for e in bm2.edges if e.is_boundary])
    bm2.free()

    print("Bordes abiertos después de cerrar", etiqueta + ":", abiertos_despues)

    return abiertos_despues

def calcular_volumen_objeto(objeto):
    bm = bmesh.new()
    bm.from_mesh(objeto.data)

    try:
        bmesh.ops.triangulate(bm, faces=bm.faces[:])
    except Exception:
        pass

    try:
        bmesh.ops.recalc_face_normals(bm, faces=bm.faces[:])
    except Exception:
        pass

    bm.normal_update()

    try:
        volumen = abs(bm.calc_volume())
    except Exception:
        volumen = 0.0

    bm.free()
    return volumen

def calcular_volumen_base_sin_cortes(objeto, snap_original):
    snap_actual = snapshot_mesh(objeto)

    restore_mesh(objeto, snap_original)
    cerrar_agujeros_para_volumen(objeto, "base_sin_cortes")
    aplicar_transform(objeto)

    volumen = calcular_volumen_objeto(objeto)
    print("Volumen base sin cortes mm3:", volumen)

    restore_mesh(objeto, snap_actual)
    return volumen

def aplicar_bisect(objeto,plane_co, plane_no,clear_outer, clear_inner):


    me= objeto.data
    bm = bmesh.new()
    bm.from_mesh(me)


    caras_antes =len(bm.faces)
    if caras_antes == 0:
        bm.free()
        raise Exception("La malla ya estaba vacía antes de cortar")


    geom= bm.verts[:] + bm.edges[:] + bm.faces[:]


    bmesh.ops.bisect_plane(
        bm,geom=geom,plane_co=plane_co,
        plane_no=plane_no,clear_outer=clear_outer,
        clear_inner=clear_inner
    )



    try:
        bmesh.ops.remove_doubles(bm, verts=bm.verts, dist=0.0001)
    except Exception:
        pass

    bm.normal_update()
    caras_despues =len(bm.faces)


    if caras_despues ==0:
        bm.free()
        raise Exception(
            "El corte ha eliminado toda la geometría. "
            "Plano=" + str(tuple(plane_co)) +
            " normal=" + str(tuple(plane_no)) +
            " clear_outer=" + str(clear_outer) +
            " clear_inner=" + str(clear_inner)
        )

    bm.to_mesh(me)
    bm.free()
    me.update()


def cortar_malla_por_lado(objeto, plane_co, plane_no, invertido):
    snap =snapshot_mesh(objeto)


    if invertido:
        intentos= [
            (True,False, "Corte invertido aplicado"),
            (False, True,"Reintentando corte invertido por el otro lado"),
        ]
    else:
        intentos= [
            (False,True, "Corte normal aplicado"),
            (True, False, "Reintentando corte normal por el otro lado"),
        ]


    errores= []

    for clear_outer, clear_inner,msg in intentos:
        try:
            aplicar_bisect(objeto,plane_co, plane_no, clear_outer=clear_outer,clear_inner=clear_inner)
            print(msg)
            return
        except Exception as ex:
            errores.append(str(ex))
            print("Intento de corte falló:", ex)
            restore_mesh(objeto, snap)

    raise Exception("No se pudo aplicar el corte en ningún sentido, los  errores son=" + " | ".join(errores))







print("Caras tras importar:", contar_caras(obj))

snap_original= snapshot_mesh(obj)

volumen_base_mm3 = calcular_volumen_base_sin_cortes(obj, snap_original)
restore_mesh(obj,snap_original)



cuts =cfg.get("cuts", [])
if not isinstance(cuts,list):
    cuts = []

print("Número de cuts:",len(cuts))

for idx, cut in enumerate(cuts):
    if not isinstance(cut, dict):
        continue

    ctype = cut.get("type")

    invert =bool(cut.get("invert", False))

    print("Aplicando cut", idx,ctype, cut)


    if ctype == "axis":
        axis= str(cut.get("axis", "Z")).upper()

        value_mm = float(cut.get("valueMm",0.0))

        if axis== "X":
            plane_co = Vector((value_mm,0.0, 0.0))
            plane_no = Vector((1.0, 0.0,0.0))
        elif axis == "Y":
            plane_co = Vector((0.0, value_mm, 0.0))
            plane_no = Vector((0.0, 1.0, 0.0))
        else:
            plane_co =Vector((0.0,0.0, value_mm))
            plane_no = Vector((0.0, 0.0, 1.0))


        cortar_malla_por_lado(obj, plane_co, plane_no,invert)
        cerrar_agujeros_para_volumen(obj, "cut_" + str(idx))
        print("Caras tras cut axis:", contar_caras(obj))

    elif ctype == "free":
        normal = cut.get("normal", [0.0, 0.0, 1.0])

        constant =float(cut.get("constant", 0.0))

        if not isinstance(normal, list) or len(normal) !=3:
            normal = [0.0,0.0, 1.0]


        plane_no = Vector((float(normal[0]), float(normal[1]),float(normal[2])))

        if plane_no.length == 0:
            print("Cut free ignorado: normal nula")
            continue


        plane_no.normalize()

        plane_co =(-constant) * plane_no

        if invert:
            plane_no = -plane_no



        cortar_malla_por_lado(obj, plane_co, plane_no, False)
        cerrar_agujeros_para_volumen(obj, "cut_" + str(idx))
        print("Caras tras cut free:", contar_caras(obj))

aplicar_transform(obj)

try:
    abiertos = cerrar_agujeros_para_volumen(obj, "final")
    if abiertos > 0:
        print("AVISO: la malla sigue teniendo bordes abiertos tras el cierre")
except Exception as ex:
    print("No se pudo cerrar la malla para volumen:", ex)

volumen_final_mm3 = calcular_volumen_objeto(obj)
print("Volumen final mm3:", volumen_final_mm3)

if len(cuts) > 0 and volumen_base_mm3 > 0:
    limite = volumen_base_mm3 * 1.02
    print("Límite volumen con cortes mm3:", limite)

    if volumen_final_mm3 > limite:
        raise Exception(
            "Volumen no fiable tras los cortes. "
            "El volumen final (" + str(volumen_final_mm3) + ") "
            "supera el volumen sin cortes (" + str(volumen_base_mm3) + ")."
        )

bpy.context.view_layer.objects.active = obj
for o in bpy.context.scene.objects:
    o.select_set(False)
obj.select_set(True)



try:
    bpy.ops.object.mode_set(mode='EDIT')
    bpy.ops.mesh.select_all(action='SELECT')
    bpy.ops.mesh.normals_make_consistent(inside=False)
    bpy.ops.mesh.quads_convert_to_tris()
    bpy.ops.object.mode_set(mode='OBJECT')
except Exception as ex:
    print("Bloque de normales/triangulación falló:", ex)
    try:
        bpy.ops.object.mode_set(mode='OBJECT')
    except Exception:
        pass

caras_finales =contar_caras(obj)
print("Caras finales antes de export:", caras_finales)

if caras_finales == 0:
    raise Exception("La malla final ha quedado vacía. No se exporta STL.")

out_dir = os.path.dirname(stl_out)
if out_dir:
    os.makedirs(out_dir, exist_ok=True)

for o in bpy.context.scene.objects:
    o.select_set(False)

obj.select_set(True)
bpy.context.view_layer.objects.active = obj
bpy.context.view_layer.update()

if os.path.exists(stl_out):
    try:
        os.remove(stl_out)
    except Exception:
        pass

export_ok= False
ultimo_error = ""


try:
    bpy.ops.export_mesh.stl(filepath=stl_out, use_selection=True, ascii=False)
    export_ok = True
    print("Export usado: bpy.ops.export_mesh.stl")
except Exception as ex:
    ultimo_error = "export_mesh.stl: " + str(ex)
    print("export_mesh.stl falló:", ex)


if (not export_ok) or (not os.path.exists(stl_out)):
    try:
        if os.path.exists(stl_out):
            os.remove(stl_out)
    except Exception:
        pass

    try:
        bpy.ops.wm.stl_export(filepath=stl_out, export_selected_objects=True, ascii_format=False)
        export_ok = True
        print("Export usado: bpy.ops.wm.stl_export")
    except Exception as ex:
        ultimo_error += " | wm.stl_export: " + str(ex)
        print("wm.stl_export falló:", ex)

if not os.path.exists(stl_out):
    raise Exception("No se creó el archivo STL de salida. " + ultimo_error)

tam = os.path.getsize(stl_out)
print("Tamaño STL exportado:", tam)

if tam <= 100:
    raise Exception("El STL exportado pesa demasiado poco y parece vacío/corrupto: " + stl_out + " bytes=" + str(tam))

print("OK STL generado en:", stl_out, "caras:", caras_finales,"bytes:", tam)

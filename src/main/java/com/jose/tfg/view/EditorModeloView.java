package com.jose.tfg.view;



import com.jose.tfg.layout.MainLayout;
import com.jose.tfg.model.Modelo3d;
import com.jose.tfg.model.Rol;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.model.VisibilidadModelo;
import com.jose.tfg.repository.Modelo3dRepository;
import com.jose.tfg.security.SecurityUserDetails;
import com.jose.tfg.service.BorradorService;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.Notification.Position;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.dom.DomEventListener;
import com.vaadin.flow.function.SerializableConsumer;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.Command;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.security.core.context.SecurityContextHolder;



import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Locale;
import java.util.Timer;
import java.util.TimerTask;
import java.util.concurrent.atomic.AtomicReference;



@JsModule("./editor3d.js")
@Route(value = "editor/:id",layout =MainLayout.class)
@PageTitle("Editor 3D")
@RolesAllowed({"CLIENTE","EMPLEADO","ADMINISTRADOR"})
public class EditorModeloView extends VerticalLayout implements BeforeEnterObserver {


    private final Modelo3dRepository repo;

    private final BorradorService borradorService;

    private Modelo3d modeloCargado;


    private Usuario usuarioEditor;

    private final H2 titulo;

    private final Div visor3d;

    private final Button btnGuardar;


    private final Button btnVolver;

    private final TextArea debugArea;

    private boolean debugEnabled;

    private String estadoActual;


    private String lastSaved;

    private transient Timer autosaveTimer;

    private transient TimerTask autosaveTask;


    private final AtomicReference<String> pendingAutosave;

    public EditorModeloView(Modelo3dRepository repo, BorradorService borradorService) {
        this.repo=repo;

        this.borradorService= borradorService;

        this.pendingAutosave =new AtomicReference<String>("");
        this.titulo=new H2("Editor 3D");

        this.visor3d= new Div();

        this.btnGuardar = new Button("Guardar");

        this.btnVolver= new Button("Volver");

        this.debugArea = new TextArea();


        this.debugEnabled =false;

        setPadding(true);
        setSpacing(true);
        setWidthFull();



        visor3d.setWidthFull();
        visor3d.setHeight("620px");
        visor3d.getStyle().set("border","1px solid rgba(0,0,0,0.12)");
        visor3d.getStyle().set("border-radius", "16px");
        visor3d.getStyle().set("overflow","hidden");
        visor3d.getStyle().set("box-shadow", "0 10px 30px rgba(0,0,0,0.08)");



        btnGuardar.addClickListener(new GuardarClick());

        btnVolver.addClickListener(new VolverClick());


        HorizontalLayout topBar =new HorizontalLayout(btnGuardar, btnVolver);

        topBar.setPadding(false);
        topBar.setSpacing(true);


        debugArea.setWidthFull();
        debugArea.setHeight("180px");
        debugArea.setReadOnly(true);
        debugArea.getStyle().set("font-family","ui-monospace, SFMono-Regular, Menlo,Monaco, Consolas, 'Liberation Mono','Courier New', monospace");

        Details debugDetails = new Details("Debug",debugArea);

        debugDetails.setOpened(false);


        add(titulo, topBar, visor3d,debugDetails);

        // parte de eventos del visor, de js a java
        visor3d.getElement()
                .addEventListener("__tfg_state_changed", new EstadoChangedListener())
                .addEventData("event.detail.state").addEventData("event.detail.reason");

        visor3d.getElement()
                .addEventListener("__tfg_cmd", new CmdListener())
                .addEventData("event.detail.cmd")
                .addEventData("event.detail.state");

        visor3d.getElement()
                .addEventListener("__tfg_log", new LogListener())
                .addEventData("event.detail.level").addEventData("event.detail.msg").addEventData("event.detail.data");


    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        String sid= event.getRouteParameters().get("id").orElse(null);
        if (sid == null) {
            event.rerouteTo("catalogo");
            return;
        }

        Long id;


        try {
            id =Long.parseLong(sid);

        } catch (Exception ex) {
            event.rerouteTo("catalogo");
            return;

        }

        modeloCargado=repo.findByIdConPropietario(id).orElse(null);

        if (modeloCargado == null) {
            event.rerouteTo("catalogo");
            return;
        }

        if (!puedeCargarModelo(modeloCargado)) {
            Notification.show("No tienes permisos para acceder a este modelo", 2500,Position.MIDDLE);
            event.rerouteTo("catalogo");
            return;
        }

        usuarioEditor =usuarioActual();

        debugEnabled=tieneQueryDebug(event);
        if (!debugEnabled) {

            try {
                Rol r =usuarioEditor.getRol();
                if (r == Rol.ADMINISTRADOR || r == Rol.EMPLEADO) {
                    debugEnabled = true;
                }

            } catch (Exception ignored) { }
        }

        titulo.setText("Personalizar: " + modeloCargado.getNombre());

        String guardado =null;

        try {
            guardado=borradorService.cargarJson(usuarioEditor, modeloCargado);

        } catch (Exception ex) {
            log("ERROR cargar borrador: " + ex.getMessage());
        }

        if (guardado == null || guardado.trim().isEmpty()) {

            guardado= defaultStateJson();
        }

        estadoActual=guardado;

        lastSaved =guardado;
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);

        if (modeloCargado == null) {
            return;
        }

        if (autosaveTimer == null) {

            autosaveTimer =new Timer(true);
        }

        String stlUrl= "/files/modelo/" + modeloCargado.getId();

        // la inicializacion del visor
        //si  se queda en blanco la mayoria de la sveces era  porque init() fallaba:
        //o ruta STL mal (404), o el editor3d.js no cargo por algun motivo o quizas el estado actual del JSON es inválido
        if (getUI().isPresent()) {
            getUI().get().getPage().executeJs(
                    "return window.tfgEditor3d.init($0,$1,$2,$3,$4)",
                    visor3d, stlUrl, estadoActual,Boolean.valueOf(debugEnabled),Boolean.FALSE
            );
        }

        log("Editor attached | modeloId=" + modeloCargado.getId() + " | userId=" + usuarioEditor.getId());
    }




    @Override
    protected void onDetach(DetachEvent detachEvent) {

        super.onDetach(detachEvent);

        try { if (autosaveTask != null) autosaveTask.cancel(); }
        catch (Exception ignored) { }


        try { if (autosaveTimer != null) autosaveTimer.cancel(); }
        catch (Exception ignored) { }

        autosaveTask =null;

        autosaveTimer=null;
    }

    // acciones de la ui

    private class GuardarClick implements com.vaadin.flow.component.ComponentEventListener<com.vaadin.flow.component.ClickEvent<Button>> {
        @Override
        public void onComponentEvent(com.vaadin.flow.component.ClickEvent<Button> event) {

            pedirEstadoAlJsYGuardar(true);

        }
    }

    private class VolverClick implements com.vaadin.flow.component.ComponentEventListener<com.vaadin.flow.component.ClickEvent<Button>> {
        @Override
        public void onComponentEvent(com.vaadin.flow.component.ClickEvent<Button> event) {
            guardarEstadoYVolver();
        }
    }

    private void guardarEstadoYVolver() {

        if (!getUI().isPresent()) {
            volver();
            return;
        }

        getUI().get().getPage().executeJs("return window.tfgEditor3d.getState($0)", visor3d).then(String.class, new SerializableConsumer<String>() {
            @Override
            public void accept(String st) {

                if (st != null && !st.trim().isEmpty()) {
                    estadoActual = st;
                    guardarNow(st, false, "volver");
                }

                volver();
            }
        });
    }



    private void volver() {
        if (!getUI().isPresent()) return;

        if (modeloCargado == null) {
            getUI().get().navigate("catalogo");
            return;
        }

        getUI().get().navigate("modelo/" + modeloCargado.getId());
    }

    // de js a eventos de java

    private class EstadoChangedListener implements DomEventListener {

        @Override
        public void handleEvent(com.vaadin.flow.dom.DomEvent domEvent) {
            String st =domEvent.getEventData().getString("event.detail.state");

            String reason=domEvent.getEventData().getString("event.detail.reason");

            if (st == null || st.trim().isEmpty()) return;

            estadoActual=st;

            scheduleAutosave(st,reason);
        }
    }

    private class CmdListener implements DomEventListener {
        @Override
        public void handleEvent(com.vaadin.flow.dom.DomEvent domEvent) {
            String cmd=domEvent.getEventData().getString("event.detail.cmd");

            String st=domEvent.getEventData().getString("event.detail.state");
            if (cmd == null) return;

            String c =cmd.trim().toLowerCase(Locale.ROOT);

            if ("save".equals(c)) {
                if (st != null && !st.trim().isEmpty()) {
                    estadoActual= st;
                    guardarNow(st, true, "cmd_save");
                } else {

                    pedirEstadoAlJsYGuardar(true);


                }
            }
        }
    }

    private class LogListener implements DomEventListener {
        @Override
        public void handleEvent(com.vaadin.flow.dom.DomEvent domEvent) {
            String lvl =domEvent.getEventData().getString("event.detail.level");

            String msg= domEvent.getEventData().getString("event.detail.msg");
            String data=domEvent.getEventData().getString("event.detail.data");



            String s= "[JS";
            if (lvl != null && !lvl.trim().isEmpty()) s += ":" + lvl.trim();

            s += "] ";

            if (msg != null) s += msg;

            if (data != null && !data.trim().isEmpty()) s += " | " + data;

            log(s);
        }
    }

    private void pedirEstadoAlJsYGuardar(final boolean notificar) {
        if (!getUI().isPresent()) return;

        getUI().get().getPage().executeJs("return window.tfgEditor3d.getState($0)",visor3d).then(String.class, new SerializableConsumer<String>() {
                    @Override
                    public void accept(String st) {
                        if (st != null && !st.trim().isEmpty()) {

                            estadoActual= st;
                            guardarNow(st, notificar, "btn_guardar");

                            return;
                        }
                        if (notificar) {
                            Notification.show("No se pudo leer el estado del visor",2500, Position.BOTTOM_START);

                        }
                        log("ERROR getState() devolvió vacío");

                    }
                });
    }

    // el autoguardado

    private void scheduleAutosave(String state, String reason) {
        if (modeloCargado == null || usuarioEditor == null) return;

        if (autosaveTimer == null) return;
        if (state == null || state.trim().isEmpty()) return;

        if (state.equals(lastSaved)) return;

        pendingAutosave.set(state);



        //el guardado inmediato solo para acciones cerradas como soltar drag, undo/redo o  cortes
        // para cambios continuos lo suyo es esperar para no saturar BBDD


        boolean immediate =false;
        if (reason != null) {
            String r =reason.trim().toLowerCase(Locale.ROOT);
            if ("drag_end".equals(r) || "undo".equals(r) || "redo".equals(r)
                    || r.startsWith("cut_")) {
                immediate =true;
            }
        }

        try { if (autosaveTask != null) autosaveTask.cancel();
        } catch (Exception ignored) { }

        if (immediate) {
            guardarNow(state,false, reason != null ? reason : "autosave_inmediato");
            return;
        }

        autosaveTask =new TimerTask() {
            @Override
            public void run() {

                String st= pendingAutosave.get();
                guardarNow(st,false, "autosave");

            }
        };

        autosaveTimer.schedule(autosaveTask,1200L);
    }

    private void guardarNow(String state, boolean notificar,String origen) {
        if (modeloCargado == null || usuarioEditor == null) return;
        if (state == null || state.trim().isEmpty()) return;

        if (state.equals(lastSaved)) return;

        try {

            borradorService.guardarJson(usuarioEditor,modeloCargado, state);
            lastSaved =state;

            log("OK guardar borrador | " + origen + " | len=" + state.length());


            if (notificar && getUI().isPresent()) {
                final UI ui =getUI().get();
                ui.access(new Command() {
                    @Override
                    public void execute() {

                        Notification.show("Guardado",1500, Position.BOTTOM_START);
                    }
                });
            }
        } catch (Exception ex) {
            log("ERROR guardar borrador | " + origen + " | " + ex.getClass().getSimpleName() + ": " + ex.getMessage());
            log(stackTrace(ex));

            if (notificar && getUI().isPresent()) {
                final String msg= mensajeCorto(ex);

                final UI ui=getUI().get();

                ui.access(new Command() {
                    @Override
                    public void execute() {
                        Notification.show(msg,4500, Position.MIDDLE);

                    }
                });
            }
        }
    }

    // algunos helpers

    private boolean puedeCargarModelo(Modelo3d m) {

        if (m == null) return false;

        Usuario u;
        try { u= usuarioActual(); } catch (Exception ex) {
            return false;
        }

        if (m.isEliminado()) {
            return u.getRol() == Rol.ADMINISTRADOR || u.getRol() == Rol.EMPLEADO;
        }

        if (m.getVisibilidad() == VisibilidadModelo.PUBLICO) return true;

        if (u.getRol() == Rol.EMPLEADO || u.getRol() == Rol.ADMINISTRADOR) return true;

        if (m.getPropietario() != null && m.getPropietario().getId() != null) {
            return m.getPropietario().getId().equals(u.getId());
        }


        return false;
    }

    private Usuario usuarioActual() {
        Object p=SecurityContextHolder.getContext().getAuthentication().getPrincipal();

        if (p instanceof SecurityUserDetails) {

            return ((SecurityUserDetails) p).getUsuario();

        }

        throw new RuntimeException("No hay usuario autenticado");
    }

    private boolean tieneQueryDebug(BeforeEnterEvent event) {
        try {

            if (event.getLocation() == null) return false;
            if (event.getLocation().getQueryParameters() == null) return false;


            if (event.getLocation().getQueryParameters().getParameters() == null) return false;

            if (!event.getLocation().getQueryParameters().getParameters().containsKey("debug")) return false;

            String v= null;
            if (event.getLocation().getQueryParameters().getParameters().get("debug") != null
                    && !event.getLocation().getQueryParameters().getParameters().get("debug").isEmpty()) {
                v= event.getLocation().getQueryParameters().getParameters().get("debug").get(0);
            }

            if (v == null) return true;
            v =v.trim();

            return "1".equals(v) || "true".equalsIgnoreCase(v) || "yes".equalsIgnoreCase(v);

        } catch (Exception ex) {

            return false;

        }
    }

    private void log(final String msg) {
        if (msg == null) return;

        System.out.println("[EditorModeloView] " + msg);


        if (!debugEnabled) return;


        final UI ui =getUI().orElse(null);
        if (ui == null) return;


        ui.access(new Command() {
            @Override
            public void execute() {
                appendDebugLine(msg);
            }
        });
    }

    private void appendDebugLine(String msg) {

        String prev=debugArea.getValue();
        if (prev == null) prev ="";

        String next= prev;

        if (prev.length() > 9000) {

            next= prev.substring(prev.length() - 6000);

        }

        next =next + (next.isEmpty() ? "" : "\n") + msg;

        debugArea.setValue(next);
    }

    private String mensajeCorto(Exception ex) {
        String m= ex.getMessage();

        if (m == null || m.trim().isEmpty()) m = ex.getClass().getSimpleName();

        if (m.length() > 220) m = m.substring(0, 220) + "...";

        return "No se pudo guardar el borrador: " + m;
    }

    private String stackTrace(Exception ex) {
        try {
            StringWriter sw= new StringWriter();
            PrintWriter pw =new PrintWriter(sw);
            ex.printStackTrace(pw);
            return sw.toString();
        } catch (Exception ignored) {
            return "(no stacktrace)";
        }
    }

    private String defaultStateJson() {
        return "{\n" +
                "  \"transform\": { \"scale\": 1.0, \"rotX\": 0, \"rotY\": 0, \"rotZ\": 0, \"pos\": [0, 0, 0] },\n" +
                "  \"cuts\": []\n" +
                "}";
    }





}

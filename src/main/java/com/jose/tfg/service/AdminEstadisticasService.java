package com.jose.tfg.service;



import com.jose.tfg.model.ConversacionChat;
import com.jose.tfg.model.EstadoConversacionChat;
import com.jose.tfg.model.EstadoGeneracionStl;
import com.jose.tfg.model.EtiquetaEnvio;
import com.jose.tfg.model.Material;
import com.jose.tfg.model.Mensaje;
import com.jose.tfg.model.Pago;
import com.jose.tfg.model.PagoEstado;
import com.jose.tfg.model.Pedido;
import com.jose.tfg.model.PedidoEstado;
import com.jose.tfg.model.PedidoItem;
import com.jose.tfg.model.Rol;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.repository.ConversacionChatRepository;
import com.jose.tfg.repository.EtiquetaEnvioRepository;
import com.jose.tfg.repository.MaterialRepository;
import com.jose.tfg.repository.MensajeRepository;
import com.jose.tfg.repository.PagoRepository;
import com.jose.tfg.repository.PedidoItemRepository;
import com.jose.tfg.repository.PedidoRepository;
import com.jose.tfg.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;




@Service
public class AdminEstadisticasService {

    private final PedidoRepository pedidoRepository;
    private final PagoRepository pagoRepository;
    private final PedidoItemRepository pedidoItemRepository;
    private final MaterialRepository materialRepository;
    private final ConversacionChatRepository conversacionChatRepository;
    private final MensajeRepository mensajeRepository;
    private final UsuarioRepository usuarioRepository;
    private final EtiquetaEnvioRepository etiquetaEnvioRepository;

    public AdminEstadisticasService(PedidoRepository pedidoRepository,PagoRepository pagoRepository,
                                    PedidoItemRepository pedidoItemRepository,MaterialRepository materialRepository,
                                    ConversacionChatRepository conversacionChatRepository,MensajeRepository mensajeRepository,
                                    UsuarioRepository usuarioRepository,EtiquetaEnvioRepository etiquetaEnvioRepository) {
        this.pedidoRepository =pedidoRepository;
        this.pagoRepository = pagoRepository;

        this.pedidoItemRepository= pedidoItemRepository;
        this.materialRepository=materialRepository;

        this.conversacionChatRepository = conversacionChatRepository;
        this.mensajeRepository = mensajeRepository;
        this.usuarioRepository = usuarioRepository;
        this.etiquetaEnvioRepository= etiquetaEnvioRepository;
    }




    @Transactional(readOnly =true)
    public DashboardData cargar() {
        List<Pedido> pedidos= pedidoRepository.findAll();
        List<Pago> pagos =pagoRepository.findAll();
        List<PedidoItem> items = pedidoItemRepository.findAll();
        List<Material> materiales= materialRepository.findAll();
        List<ConversacionChat> conversaciones = conversacionChatRepository.findAll();
        List<Mensaje> mensajes = mensajeRepository.findAll();
        List<Usuario> usuarios =usuarioRepository.findAll();
        List<EtiquetaEnvio> etiquetas = etiquetaEnvioRepository.findAll();


        LocalDateTime inicioHoy = LocalDate.now().atStartOfDay();

        LocalDateTime inicioMes =LocalDate.now().withDayOfMonth(1).atStartOfDay();

        DashboardData data= new DashboardData();


        data.totalPedidos= pedidos.size();

        data.pedidosHoy= (int) pedidos.stream()
                .filter(p -> p.getFechaCreacion() != null && !p.getFechaCreacion().isBefore(inicioHoy)).count();

        data.pedidosPendientes =(int) pedidos.stream()
                .filter(p -> p.getEstado() == PedidoEstado.PENDIENTE)
                .count();

        data.listosImprimir = (int) pedidos.stream()
                .filter(p -> p.getEstado() == PedidoEstado.IMPRIMIENDO)
                .count();

        data.enProduccion = (int) pedidos.stream()
                .filter(p -> p.getEstado() == PedidoEstado.ASIGNADO)
                .count();

        data.cancelados =(int) pedidos.stream().filter(p -> p.getEstado() == PedidoEstado.CANCELADO).count();

        data.totalClientes = (int) usuarios.stream()
                .filter(u -> u.getRol() == Rol.CLIENTE).count();

        data.totalEmpleados= (int) usuarios.stream()
                .filter(u -> u.getRol() == Rol.EMPLEADO || u.getRol() == Rol.ADMINISTRADOR)
                .count();

        data.ingresosTotales =pagos.stream()
                .filter(p -> p.getEstado() == PagoEstado.PAGADO).map(Pago::getImporte)
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);

        data.ingresosMes = pagos.stream()
                .filter(p -> p.getEstado() == PagoEstado.PAGADO)
                .filter(p -> p.getFechaCreacion() != null && !p.getFechaCreacion().isBefore(inicioMes)).map(Pago::getImporte)
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);

        data.pagosPendientes = (int) pagos.stream()
                .filter(p -> p.getEstado() == PagoEstado.PENDIENTE).count();

        data.pagosFallidos= (int) pagos.stream()
                .filter(p -> p.getEstado() == PagoEstado.FALLIDO)
                .count();

        long pedidosPagados =pagos.stream()
                .filter(p -> p.getEstado() == PagoEstado.PAGADO).count();



        if (pedidosPagados > 0) {
            data.ticketMedio =data.ingresosTotales.divide(BigDecimal.valueOf(pedidosPagados), 2,RoundingMode.HALF_UP);
        } else {
            data.ticketMedio =BigDecimal.ZERO;
        }




        data.stlPendientes = (int) items.stream()
                .filter(i -> i.getEstadoGeneracion() == EstadoGeneracionStl.PENDIENTE
                        || i.getEstadoGeneracion() == EstadoGeneracionStl.JSON_APLICADO) .count();

        data.stlError= (int) items.stream()
                .filter(i -> i.getEstadoGeneracion() == EstadoGeneracionStl.ERROR).count();

        data.stlGenerados = (int) items.stream()
                .filter(i -> i.getEstadoGeneracion() == EstadoGeneracionStl.GENERADO).count();

        data.chatsAbiertos = (int) conversaciones.stream().filter(c -> c.getEstado() == EstadoConversacionChat.ABIERTA).count();

        data.chatsPendientesStaff =(int) conversaciones.stream()
                .filter(c -> c.getEstado() == EstadoConversacionChat.PENDIENTE_STAFF).count();



        data.chatsPendientesCliente = (int) conversaciones.stream()
                .filter(c -> c.getEstado() == EstadoConversacionChat.PENDIENTE_CLIENTE).count();

        data.mensajesSinLeerStaff= (int) mensajes.stream()
                .filter(m -> !m.isLeido()).filter(m -> m.getDestinatario() != null)
                .filter(m -> m.getDestinatario().getRol() == Rol.EMPLEADO || m.getDestinatario().getRol() == Rol.ADMINISTRADOR).count();

        data.stockBajo =(int) materiales.stream().filter(m -> m.getStockGramos() != null && m.getStockGramos() <= 500f).count();

        data.etiquetasGeneradas= etiquetas.size();

        data.enviosModoTest = (int) etiquetas.stream().filter(EtiquetaEnvio::isModoTest).count();



        data.ultimosPedidos =construirUltimosPedidos(pedidos);

        data.materialesBajoStock = construirMaterialesBajoStock(materiales);

        data.materialesMasUsados=construirMaterialesMasUsados(items);
        data.repartoPedidos = construirRepartoPedidos(pedidos);


        data.repartoPagos = construirRepartoPagos(pagos);

        return data;
    }




    private List<PedidoMini> construirUltimosPedidos(List<Pedido> pedidos) {
        List<PedidoMini> lista = new ArrayList<>();

        pedidos.stream()
                .sorted(Comparator.comparing(Pedido::getFechaCreacion,
                        Comparator.nullsLast(Comparator.naturalOrder())).reversed())
                .limit(8)
                .forEach(p -> {
                    PedidoMini x= new PedidoMini();
                    x.id= p.getId();
                    x.fecha = p.getFechaCreacion();
                    x.estado =p.getEstado() != null ? p.getEstado().name() : "-";
                    x.cliente = p.getCliente() != null ? p.getCliente().getEmail() : "-";
                    x.total = p.getPrecioTotal() != null ? p.getPrecioTotal() : BigDecimal.ZERO;
                    x.asignadoA =p.getEmpleadoAsignado() != null ? p.getEmpleadoAsignado().getNombre() : "—";
                    lista.add(x);
                });


        return lista;
    }



    private List<MaterialStockMini> construirMaterialesBajoStock(List<Material> materiales) {
        List<MaterialStockMini> lista= new ArrayList<>();

        materiales.stream()
                .filter(m -> m.getStockGramos() != null && m.getStockGramos() <= 500f)
                .sorted(Comparator.comparing(Material::getStockGramos, Comparator.nullsLast(Comparator.naturalOrder())))
                .forEach(m -> {
                    MaterialStockMini x =new MaterialStockMini();
                    x.material= nombreMaterial(m);
                    x.stockGramos =m.getStockGramos() != null ? m.getStockGramos() : 0f;
                    x.precioCm3 = m.getPrecioPorCm3() != null ? m.getPrecioPorCm3() : BigDecimal.ZERO;
                    lista.add(x);
                });


        return lista;
    }



    private List<MaterialUsoMini> construirMaterialesMasUsados(List<PedidoItem> items) {
        Map<String,Integer> cantidades =new HashMap<>();
        Map<String, BigDecimal> ingresos=new HashMap<>();

        for (PedidoItem it : items) {
            String clave = it.getMaterial() != null ? nombreMaterial(it.getMaterial()) : "Sin material";
            int cant =Math.max(1, it.getCantidad());
            cantidades.put(clave,cantidades.getOrDefault(clave, 0) + cant);

            BigDecimal linea=it.getPrecioLinea() != null ? it.getPrecioLinea() : BigDecimal.ZERO;
            ingresos.put(clave, ingresos.getOrDefault(clave, BigDecimal.ZERO).add(linea));
        }



        List<MaterialUsoMini> lista= new ArrayList<>();
        for (Map.Entry<String, Integer> e : cantidades.entrySet()) {
            MaterialUsoMini x = new MaterialUsoMini();
            x.material = e.getKey();
            x.unidades =e.getValue();
            x.ingresos = ingresos.getOrDefault(e.getKey(),BigDecimal.ZERO);
            lista.add(x);
        }


        lista.sort(Comparator.comparing(MaterialUsoMini::getUnidades).reversed());
        if (lista.size() >6) {
            return new ArrayList<>(lista.subList(0, 6));
        }
        return lista;
    }

    private List<EstadoMini> construirRepartoPedidos(List<Pedido> pedidos) {
        Map<String, Integer> mapa= new HashMap<>();
        for (Pedido p : pedidos) {
            String k=p.getEstado() != null ? p.getEstado().name() : "SIN_ESTADO";
            mapa.put(k, mapa.getOrDefault(k, 0) + 1);
        }




        List<EstadoMini> lista= new ArrayList<>();
        for (Map.Entry<String, Integer> e : mapa.entrySet()) {
            EstadoMini x = new EstadoMini();
            x.nombre = e.getKey();
            x.total =e.getValue();
            lista.add(x);
        }

        lista.sort(Comparator.comparing(EstadoMini::getTotal).reversed());
        return lista;
    }

    private List<EstadoMini> construirRepartoPagos(List<Pago> pagos) {
        Map<String, Integer> mapa=new HashMap<>();
        for (Pago p : pagos) {
            String k = p.getEstado() != null ? p.getEstado().name() : "SIN_ESTADO";
            mapa.put(k, mapa.getOrDefault(k, 0) + 1);
        }



        List<EstadoMini> lista= new ArrayList<>();
        for (Map.Entry<String, Integer> e : mapa.entrySet()) {
            EstadoMini x = new EstadoMini();
            x.nombre =e.getKey();
            x.total=e.getValue();
            lista.add(x);
        }



        lista.sort(Comparator.comparing(EstadoMini::getTotal).reversed());
        return lista;
    }

    private String nombreMaterial(Material m) {
        String tipo= m.getTipo() != null ? m.getTipo() : "Material";
        String color = m.getColor() != null ? m.getColor() : "Sin color";
        return tipo + " - " + color;
    }




    public static class DashboardData {

        private int totalPedidos;
        private int pedidosHoy;
        private int pedidosPendientes;
        private int listosImprimir;
        private int enProduccion;
        private int cancelados;
        private int totalClientes;
        private int totalEmpleados;
        private BigDecimal ingresosTotales= BigDecimal.ZERO;
        private BigDecimal ingresosMes = BigDecimal.ZERO;
        private BigDecimal ticketMedio = BigDecimal.ZERO;
        private int pagosPendientes;
        private int pagosFallidos;
        private int stlPendientes;
        private int stlError;
        private int stlGenerados;
        private int chatsAbiertos;
        private int chatsPendientesStaff;
        private int chatsPendientesCliente;
        private int mensajesSinLeerStaff;
        private int stockBajo;
        private int etiquetasGeneradas;
        private int enviosModoTest;



        private List<PedidoMini> ultimosPedidos= new ArrayList<>();
        private List<MaterialStockMini> materialesBajoStock = new ArrayList<>();
        private List<MaterialUsoMini> materialesMasUsados = new ArrayList<>();
        private List<EstadoMini> repartoPedidos = new ArrayList<>();
        private List<EstadoMini> repartoPagos =new ArrayList<>();



        public int getTotalPedidos() { return totalPedidos; }

        public int getPedidosHoy() { return pedidosHoy;}

        public int getPedidosPendientes() { return pedidosPendientes; }
        public int getListosImprimir() { return listosImprimir; }
        public int getEnProduccion() { return enProduccion; }
        public int getCancelados() { return cancelados; }
        public int getTotalClientes() { return totalClientes; }

        public int getTotalEmpleados() { return totalEmpleados;}
        public BigDecimal getIngresosTotales() { return ingresosTotales; }
        public BigDecimal getIngresosMes() { return ingresosMes; }
        public BigDecimal getTicketMedio() { return ticketMedio; }
        public int getPagosPendientes() { return pagosPendientes; }
        public int getPagosFallidos() { return pagosFallidos; }
        public int getStlPendientes() { return stlPendientes; }
        public int getStlError() { return stlError;}
        public int getStlGenerados() { return stlGenerados; }
        public int getChatsAbiertos() { return chatsAbiertos; }
        public int getChatsPendientesStaff() { return chatsPendientesStaff; }
        public int getChatsPendientesCliente() { return chatsPendientesCliente; }
        public int getMensajesSinLeerStaff() { return mensajesSinLeerStaff; }
        public int getStockBajo() { return stockBajo; }
        public int getEtiquetasGeneradas() { return etiquetasGeneradas; }
        public int getEnviosModoTest() { return enviosModoTest; }

        public List<PedidoMini> getUltimosPedidos() { return ultimosPedidos;}

        public List<MaterialStockMini> getMaterialesBajoStock() { return materialesBajoStock; }
        public List<MaterialUsoMini> getMaterialesMasUsados() { return materialesMasUsados; }
        public List<EstadoMini> getRepartoPedidos() { return repartoPedidos; }
        public List<EstadoMini> getRepartoPagos() { return repartoPagos; }
    }

    public static class PedidoMini {

        private Long id;
        private LocalDateTime fecha;
        private String cliente;
        private String estado;
        private BigDecimal total;
        private String asignadoA;
        public Long getId() { return id; }
        public LocalDateTime getFecha() { return fecha;}
        public String getCliente() { return cliente; }
        public String getEstado() { return estado; }
        public BigDecimal getTotal() { return total; }
        public String getAsignadoA() { return asignadoA;}

    }



    public static class MaterialStockMini {

        private String material;
        private float stockGramos;
        private BigDecimal precioCm3;

        public String getMaterial() { return material; }
        public float getStockGramos() { return stockGramos;}
        public BigDecimal getPrecioCm3() { return precioCm3; }

    }

    public static class MaterialUsoMini {
        private String material;
        private int unidades;

        private BigDecimal ingresos;

        public String getMaterial() { return material;}
        public int getUnidades() { return unidades;}
        public BigDecimal getIngresos() { return ingresos; }
    }

    public static class EstadoMini {
        
        private String nombre;
        private int total;

        public String getNombre() { return nombre;}
        public int getTotal() { return total; }
    }
}
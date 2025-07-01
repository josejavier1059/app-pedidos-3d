package com.jose.tfg.service;

import com.jose.tfg.model.TipoVerificacion;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.model.VerificacionEmail;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import com.jose.tfg.repository.VerificacionEmailRepository;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Random;






@Service
public class VerificacionService {



    private final VerificacionEmailRepository verificacionRepo;


    private final EmailService emailService;




    private final ThreadLocal<TipoVerificacion> tipoActual= new ThreadLocal<>();



    public VerificacionService(VerificacionEmailRepository verificacionRepo,EmailService emailService) {

        this.verificacionRepo =verificacionRepo;

        this.emailService= emailService;
    }

    public void generar(Usuario usuario,TipoVerificacion tipo, String nuevoValor,String destinoEmail) {


        Random r =new Random();

        int n= r.nextInt(900_000) + 100_000;


        String codigo = Integer.toString(n);

        LocalDateTime caduca =LocalDateTime.now().plusMinutes(10);

        VerificacionEmail v= new VerificacionEmail();

        v.setUsuario(usuario);
        v.setCodigo(codigo);


        v.setExpiracion(caduca);
        v.setTipo(tipo);

        v.setNuevoValor(nuevoValor);

        verificacionRepo.save(v);
        tipoActual.set(tipo);


        emailService.enviar(destinoEmail,tipo,codigo);
    }

    private final Map<String, Integer> intentosFallidos =new HashMap<>();

    private final Map<String,LocalDateTime> bloqueadosHasta=new HashMap<>();



    public boolean verificar(Usuario usuario, TipoVerificacion tipo,String codigoIngresado) {



        String clave =usuario.getId() + "_" + tipo.name();


        if (bloqueadosHasta.containsKey(clave)) {

            LocalDateTime desbloqueo= bloqueadosHasta.get(clave);

            if (desbloqueo.isAfter(LocalDateTime.now())) {

                return false;

            } else {
                bloqueadosHasta.remove(clave);

                intentosFallidos.remove(clave);
            }
        }

        Optional<VerificacionEmail> posible=verificacionRepo.findByUsuarioAndCodigoAndTipo(usuario,codigoIngresado, tipo);

        if (posible.isEmpty())
        {


            intentosFallidos.put(clave,intentosFallidos.getOrDefault(clave, 0) + 1);
            if (intentosFallidos.get(clave) >=5) {

                bloqueadosHasta.put(clave, LocalDateTime.now().plusMinutes(15));
            }
            return false;

        }

        VerificacionEmail entrada= posible.get();

        if (entrada.getExpiracion().isBefore(LocalDateTime.now())) {

            return false;
        }



        intentosFallidos.remove(clave);
        bloqueadosHasta.remove(clave);

        tipoActual.set(tipo);


        return true;
    }


    public Optional<String> obtenerNuevoValor(Usuario usuario,TipoVerificacion tipo) {


        return verificacionRepo.findTopByUsuarioAndTipoOrderByExpiracionDesc(usuario,tipo).filter(v -> v.getExpiracion().isAfter(LocalDateTime.now())).map(VerificacionEmail::getNuevoValor);
    }

    public void eliminarCodigo(Usuario usuario,TipoVerificacion tipo) {


        verificacionRepo.findTopByUsuarioAndTipoOrderByExpiracionDesc(usuario,tipo).ifPresent(verificacionRepo::delete);

    }

    public TipoVerificacion getTipoEnCurso() {

        return tipoActual.get();
    }
}

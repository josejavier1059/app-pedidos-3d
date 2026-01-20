package com.jose.tfg.service;



import com.jose.tfg.model.EdicionBorrador;
import com.jose.tfg.model.Modelo3d;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.repository.EdicionBorradorRepository;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;

@Service
public class BorradorService {

    private final EdicionBorradorRepository repo;

    public BorradorService(EdicionBorradorRepository repo) {

        this.repo=repo;

    }

    public String cargarJson(Usuario u, Modelo3d m) {


        if (u == null || m == null){
            return null;
        }
        if (u.getId() == null || m.getId() == null){
            return null;
        }

        return repo.findByUsuarioIdAndModeloId(u.getId(),m.getId()).map(EdicionBorrador::getConfiguracionJson).orElse(null);

    }


    public void guardarJson(Usuario u, Modelo3d m, String json) {


        if (u == null || m == null){
            return;
        }
        if (u.getId() == null || m.getId() == null) {
            return;
        }

        EdicionBorrador b = repo.findByUsuarioIdAndModeloId(u.getId(),m.getId()).orElseGet(EdicionBorrador::new);

        b.setUsuario(u);

        b.setModelo(m);
        b.setConfiguracionJson(json);

        b.setFechaMod(LocalDateTime.now());


        repo.save(b);
    }
}

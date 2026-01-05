package com.jose.tfg.controller;




import com.jose.tfg.model.Modelo3d;
import com.jose.tfg.model.Usuario;
import com.jose.tfg.model.VisibilidadModelo;
import com.jose.tfg.repository.Modelo3dRepository;
import com.jose.tfg.security.SecurityUserDetails;
import com.jose.tfg.service.StorageService;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;



import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;



@RestController
@RequestMapping("/files")
public class FileController {

    private final Modelo3dRepository repo;
    private final StorageService storage;

    public FileController(Modelo3dRepository repo, StorageService storage) {
        this.repo =repo;
        this.storage=storage;
    }

    @GetMapping("/preview/{id}")
    public ResponseEntity<Resource> preview(@PathVariable Long id) {

        Modelo3d m =repo.findById(id).orElse(null);

        if (m==null) return ResponseEntity.notFound().build();

        // Si no hay preview generada,no hay sentido en seguir buscando
        if (m.getPreviewRuta() ==null || m.getPreviewRuta().trim().isEmpty()) {
            return ResponseEntity.notFound().build();
        }


        if (!puedeVer(m)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        try {

            Path p=storage.resolverRutaRelativa(m.getPreviewRuta());
            if (!Files.exists(p)) return ResponseEntity.notFound().build();

            return ResponseEntity.ok()
                    .contentType(MediaType.IMAGE_PNG)
                    //las previews no cambian casi nunca ,no renta recargar el disco en cada request
                    .cacheControl(CacheControl.maxAge(3600,TimeUnit.SECONDS))
                    .body(new FileSystemResource(p.toFile()));

        } catch (Exception e) {

            return ResponseEntity.status(500).build();
        }
    }




    @GetMapping("/modelo/{id}")
    public ResponseEntity<Resource> modelo(@PathVariable Long id) {

        Modelo3d m =repo.findById(id).orElse(null);

        if (m ==null) return ResponseEntity.notFound().build();



        if (!puedeVerStl(m)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        if (m.getArchivoRuta() ==null || m.getArchivoRuta().trim().isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }

        try {


            Path p =storage.resolverRutaRelativa(m.getArchivoRuta());

            if (!Files.exists(p)) return ResponseEntity.notFound().build();

            String nombre= "modelo_" + m.getId() + ".stl";
            if (m.getNombreArchivoOriginal() != null && !m.getNombreArchivoOriginal().trim().isEmpty()) {
                nombre=m.getNombreArchivoOriginal().trim();
                if (!nombre.toLowerCase().endsWith(".stl")) {
                    nombre =nombre + ".stl";
                }
            }

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType("model/stl"))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\""+ nombre + "\"")
                    .body(new FileSystemResource(p.toFile()));

        } catch (Exception e) {

            return ResponseEntity.status(500).build();

        }
    }



    private boolean puedeVerStl(Modelo3d m) {

        if (m.getVisibilidad() == VisibilidadModelo.PRIVADO) {

            return puedeVer(m);
        }

        Authentication auth =SecurityContextHolder.getContext().getAuthentication();

        if (auth ==null || !auth.isAuthenticated()) {
            return false;
        }

        Object principal= auth.getPrincipal();

        if (principal !=null && "anonymousUser".equals(principal.toString())) {
            return false;
        }

        return true;
    }







    private boolean puedeVer(Modelo3d m) {


        if (m.getVisibilidad()==VisibilidadModelo.PUBLICO) return true;

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth ==null || !auth.isAuthenticated()) return false;

        //empleado/Admin puede ver cualquier preview? quizas no por privacidad--->revisar en un futuro
        boolean esStaff=auth.getAuthorities().stream().anyMatch(a ->
                a.getAuthority().equals("ROLE_EMPLEADO") ||
                        a.getAuthority().equals("ROLE_ADMINISTRADOR")
        );


        if (esStaff) return true;

        Object principal= auth.getPrincipal();
        if (principal instanceof SecurityUserDetails) {

            SecurityUserDetails sud =(SecurityUserDetails) principal;

            Usuario u=sud.getUsuario();

            return m.getPropietario() !=null && m.getPropietario().getId() !=null
                    && m.getPropietario().getId().equals(u.getId());
        }


        return false;
    }
}

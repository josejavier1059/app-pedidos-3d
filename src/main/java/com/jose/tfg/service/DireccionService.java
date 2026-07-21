package com.jose.tfg.service;

import org.springframework.stereotype.Service;


@Service
public class DireccionService {

    public String construirDireccionPerfil(
            String calle,String numero,String piso,
            String cp,String ciudad) {


        calle= limpiarParte(calle);

        numero=limpiarParte(numero);
        piso =limpiarParte(piso);
        cp= limpiarParte(cp);

        ciudad=limpiarParte(ciudad);

        if (calle.isBlank()|| numero.isBlank()|| cp.isBlank() || ciudad.isBlank()) {
            throw new IllegalArgumentException("Completa calle, número, código postal y ciudad");
        }



        if (!cp.matches("\\d{5}")) {
            throw new IllegalArgumentException(
                    "El código postal debe tener 5 números");
        }


        if (piso.isBlank()) {
            piso="-";
        }


        String direccion = calle + "/" + numero + "/" + piso + "/" + cp + "/" + ciudad;

        if (direccion.length()> 180) {
            throw new IllegalArgumentException("La dirección es demasiado larga");
        }


        return direccion;
    }



    public DatosDireccion separarDireccionPerfil(
            String direccion){

        DatosDireccion datos=new DatosDireccion();
        if (direccion ==null || direccion.isBlank()) {
            return datos;
        }


        String[] partes=direccion.split("/",-1);

        if (partes.length >=5) {

            datos.setCalle(
                    limpiarParte(partes[0]));

            datos.setNumero(
                    limpiarParte(partes[1])
            );

            datos.setPiso(limpiarPiso(partes[2]));

            datos.setCodigoPostal(limpiarParte(partes[3]));

            StringBuilder ciudad=new StringBuilder();

            for (int i=4;i<partes.length;i++){


                if (ciudad.length() >0) {

                    ciudad.append(" ");
                }


                ciudad.append(partes[i]);
            }

            datos.setCiudad(limpiarParte(ciudad.toString()));


            return datos;
        }

        if (partes.length== 4) {


            datos.setCalle(limpiarParte(partes[0]));
            datos.setNumero(limpiarParte(partes[1]));
            if (pareceCodigoPostal(partes[2])){


                datos.setCodigoPostal(
                        limpiarParte(partes[2]));



                datos.setCiudad(limpiarParte(partes[3]));


            } else {

                datos.setPiso(limpiarPiso(partes[2]));
                datos.setCodigoPostal(limpiarParte(partes[3]));
            }

            return datos;
        }

        if (partes.length ==3) {


            datos.setCalle(limpiarParte(partes[0]));


            if (pareceCodigoPostal(partes[1])){


                datos.setCodigoPostal(
                        limpiarParte(partes[1]));

                datos.setCiudad(limpiarParte(partes[2]));

            } else {


                datos.setNumero(limpiarParte(partes[1]));
                datos.setCodigoPostal(limpiarParte(partes[2]));

            }


            return datos;
        }

        if (partes.length ==2) {

            datos.setCalle(limpiarParte(partes[0]));
            if (pareceCodigoPostal(partes[1])){

                datos.setCodigoPostal(

                        limpiarParte(partes[1])
                );
            } else {
                datos.setNumero(limpiarParte(partes[1]));
            }


            return datos;
        }





        datos.setCalle(limpiarParte(direccion));
        return datos;
    }

    public String construirLineaEntrega(String calle,String numero,String piso){
        calle=limpiarParte(calle);

        numero= limpiarParte(numero);
        piso=limpiarPiso(piso);

        String linea =calle;


        if (!numero.isBlank()) {
            linea += " " + numero;
        }

        if (!piso.isBlank()) {
            linea += ", " + piso;
        }


        return linea.trim();
    }

    private String limpiarParte(String texto){
        if (texto == null) {
            return "";

        }

        return texto.trim().replace("/"," ").replaceAll("\\s+"," ");

    }

    private String limpiarPiso(String piso){
        piso= limpiarParte(piso);


        if (piso.equals("-")){
            return "";
        }

        return piso;
    }



    private boolean pareceCodigoPostal(
            String texto
    ) {


        texto = limpiarParte(texto);


        return texto.matches("\\d{5}");
    }



    public static class DatosDireccion {

        private String calle = "";

        private String numero= "";
        private String piso="";

        private String codigoPostal= "";
        private String ciudad ="";


        public String getCalle() {
            return calle;
        }

        public void setCalle(String calle) {
            this.calle=calle != null ? calle : "";
        }
        public String getNumero() {return numero;}



        public void setNumero(String numero) {
            this.numero=numero != null ? numero : "";
        }

        public String getPiso() {return piso;}

        public void setPiso(String piso) {
            this.piso=piso != null ? piso : "";
        }



        public String getCodigoPostal() {
            return codigoPostal;
        }



        public void setCodigoPostal(String codigoPostal){


            this.codigoPostal=codigoPostal != null ? codigoPostal : "";
        }



        public String getCiudad() {
            return ciudad;
        }

        public void setCiudad(String ciudad) {

            this.ciudad= ciudad != null ? ciudad : "";
        }
    }
    
}
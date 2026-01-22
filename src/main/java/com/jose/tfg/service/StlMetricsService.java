package com.jose.tfg.service;

import org.springframework.stereotype.Service;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

@Service
public class StlMetricsService {

    public static class Metrics {

        public double minX=Double.POSITIVE_INFINITY, minY = Double.POSITIVE_INFINITY, minZ = Double.POSITIVE_INFINITY;
        public double maxX= Double.NEGATIVE_INFINITY, maxY = Double.NEGATIVE_INFINITY, maxZ = Double.NEGATIVE_INFINITY;

        public double signedVolumeMm3= 0.0;



        public double sizeXmm() {
            return maxX - minX;
        }


        public double sizeYmm() {
            return maxY - minY;
        }


        public double sizeZmm() {
            return maxZ - minZ;
        }



        public double volumeCm3() {

            return Math.abs(signedVolumeMm3) /1000.0;


        }
    }



    public Metrics calcular(Path stlPath) throws IOException {
        if (stlPath == null) throw new IllegalArgumentException("stlPath es null");


        if (!Files.exists(stlPath)) throw new FileNotFoundException("No existe el STL: " + stlPath);

        long fileSize =Files.size(stlPath);


        boolean bin= pareceBinario(stlPath,fileSize);

        if (bin) return leerBinario(stlPath);


        return leerAscii(stlPath);
    }



    private boolean pareceBinario(Path p, long fileSize) {

        try (InputStream in=Files.newInputStream(p)) {


            byte[] head =in.readNBytes(84);


            if (head.length <84) return false;

            ByteBuffer bb= ByteBuffer.wrap(head, 80, 4).order(ByteOrder.LITTLE_ENDIAN);
            long n=Integer.toUnsignedLong(bb.getInt());

            long expected= 84L + 50L * n;

            return expected == fileSize;

        } catch (Exception e) {

            return false;
        }
    }

    private Metrics leerBinario(Path p) throws IOException {

        Metrics m= new Metrics();

        try (InputStream raw= Files.newInputStream(p);
             BufferedInputStream in=new BufferedInputStream(raw)) {

            in.readNBytes(80);

            byte[] countBytes= in.readNBytes(4);
            if (countBytes.length< 4) throw new IOException("STL binario corrupto (triCount incompleto)");

            ByteBuffer bbCount =ByteBuffer.wrap(countBytes).order(ByteOrder.LITTLE_ENDIAN);


            long triCount=Integer.toUnsignedLong(bbCount.getInt());

            byte[] tri=new byte[50];

            for (long i =0; i < triCount; i++) {

                int r=in.readNBytes(tri, 0,50);


                if (r< 50) throw new IOException("STL binario corrupto (triángulo incompleto)");


                ByteBuffer b= ByteBuffer.wrap(tri).order(ByteOrder.LITTLE_ENDIAN);


                b.getFloat(); b.getFloat(); b.getFloat();

                double[] v1=readVec3(b);

                double[] v2= readVec3(b);

                double[] v3=readVec3(b);



                acumBounds(m,v1);
                acumBounds(m, v2);


                acumBounds(m,v3);

                m.signedVolumeMm3 += signedTetraVolume(v1, v2,v3);
            }
        }

        return m;
    }




    private Metrics leerAscii(Path p) throws IOException {

        Metrics m= new Metrics();

        try (BufferedReader br=Files.newBufferedReader(p,StandardCharsets.UTF_8)) {

            double[][] tri =new double[3][];


            int idx =0;

            String line;
            while ((line= br.readLine()) != null) {

                line =line.trim();


                if (!line.startsWith("vertex")) continue;

                String[] parts= line.split("\\s+");
                if (parts.length< 4) continue;

                double x =Double.parseDouble(parts[1]);
                double y= Double.parseDouble(parts[2]);
                double z=Double.parseDouble(parts[3]);

                tri[idx++]= new double[]{x, y,z};

                if (idx == 3) {

                    double[] v1 =tri[0], v2= tri[1], v3 = tri[2];

                    acumBounds(m,v1);
                    acumBounds(m, v2);
                    acumBounds(m,v3);

                    m.signedVolumeMm3 += signedTetraVolume(v1, v2,v3);

                    idx =0;
                }

            }
        }

        return m;
    }

    private double[] readVec3(ByteBuffer b) {
        return new double[]{ b.getFloat(),b.getFloat(), b.getFloat() };
    }





    private void acumBounds(Metrics m, double[] v) {



        if (v[0]< m.minX) m.minX = v[0];
        if (v[1] < m.minY) m.minY =v[1];
        if (v[2] < m.minZ) m.minZ= v[2];
        if (v[0] > m.maxX) m.maxX = v[0];
        if (v[1] > m.maxY) m.maxY=v[1];
        if (v[2] > m.maxZ) m.maxZ= v[2];


    }


    private double signedTetraVolume(double[] v1, double[] v2,double[] v3) {

        double cx=v2[1]*v3[2]- v2[2]*v3[1];
        double cy= v2[2]*v3[0] -v2[0]*v3[2];
        double cz=v2[0]*v3[1] - v2[1]*v3[0];

        return (v1[0]*cx + v1[1]*cy + v1[2]*cz)/ 6.0;




    }
}

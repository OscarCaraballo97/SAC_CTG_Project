package sac_ctg;

public class MapaCartagena {

    public static String obtenerNombreZona(double lat, double lon) {

        if (lat > 10.4350) {
            if (lon < -75.5100) return "CRESPO / AEROPUERTO";
            return "LA BOQUILLA / ZONA NORTE";
        }

        if (lat > 10.4150) {
            if (lon < -75.5450) return "CENTRO HISTÓRICO / SAN DIEGO";
            if (lon < -75.5350) return "MARBELLA / CABRERO";
            if (lon < -75.5250) return "TORICES / SANTA RITA";
            return "CANAPOTE / DANIEL LEMAITRE";
        }

        if (lat > 10.3950 && lon < -75.5250) {
            if (lon < -75.5580) return "EL LAGUITO";
            if (lon < -75.5500) return "CASTILLOGRANDE / BOCAGRANDE";
            if (lon < -75.5400) return "BAHÍA DE CARTAGENA";
            if (lon < -75.5300) return "BARRIO MANGA";
            return "PIE DE LA POPA / LO AMADOR";
        }


        if (lon < -75.5300) return "MAMONAL / ZONA INDUSTRIAL";
        if (lon < -75.5100) return "EL BOSQUE / ALTO BOSQUE";
        if (lon < -75.5000) return "EL SOCORRO / BLAS DE LEZO";
        if (lon < -75.4900) return "SAN FERNANDO / TERNERA";

        return "OLAYA HERRERA / EL POZÓN";
    }
}
package sac_ctg;

public class MapaCartagena {

    // Método estático: Cualquiera puede llamarlo sin instanciar la clase
    public static String obtenerNombreZona(double lat, double lon) {
        // 1. ZONA PENÍNSULA
        if (lat < 10.3980 && lon < -75.5580) return "EL LAGUITO";
        if (lat < 10.4020 && lon >= -75.5580 && lon < -75.5520) return "CASTILLOGRANDE";
        if (lat >= 10.4020 && lat < 10.4150 && lon < -75.5500) return "BOCAGRANDE";

        // 2. CENTRO HISTÓRICO Y ALREDEDORES
        if (lat >= 10.4200 && lat < 10.4280 && lon < -75.5470) return "CENTRO HISTÓRICO";
        if (lat >= 10.4260 && lat < 10.4300 && lon < -75.5450) return "SAN DIEGO";
        if (lat >= 10.4180 && lat < 10.4250 && lon >= -75.5470 && lon < -75.5420) return "GETSEMANÍ";
        if (lat >= 10.4250 && lat < 10.4350 && lon >= -75.5420 && lon < -75.5350) return "EL CABRERO";
        if (lat >= 10.4350 && lat < 10.4450 && lon < -75.5300) return "MARBELLA";

        // 3. ZONA NORTE
        if (lat >= 10.4450 && lon < -75.5200) return "CRESPO";
        if (lat >= 10.4500) return "LA BOQUILLA";

        // 4. MANGA Y PIE DE LA POPA
        if (lat >= 10.4050 && lat < 10.4200 && lon >= -75.5400 && lon < -75.5320) return "BARRIO MANGA";
        if (lat >= 10.4150 && lat < 10.4250 && lon >= -75.5320 && lon < -75.5250) return "PIE DE LA POPA";
        if (lat >= 10.4250 && lat < 10.4350 && lon >= -75.5300 && lon < -75.5200) return "TORICES";

        // 5. CORREDOR DE CARGA
        if (lat >= 10.3950 && lat < 10.4050 && lon >= -75.5350 && lon < -75.5250) return "EL BOSQUE";
        if (lat >= 10.3850 && lat < 10.3950 && lon >= -75.5350 && lon < -75.5250) return "ALTO BOSQUE";

        // 6. ZONA INDUSTRIAL
        if (lat < 10.3800 && lon < -75.5000) return "MAMONAL";
        if (lat < 10.3800 && lon >= -75.5000) return "PASACABALLOS";

        // 7. ZONA SUROCCIDENTAL
        if (lat >= 10.3850 && lat < 10.4000 && lon >= -75.5200 && lon < -75.5100) return "BLAS DE LEZO";
        if (lat >= 10.3800 && lat < 10.3900 && lon >= -75.5100 && lon < -75.5000) return "EL SOCORRO";
        if (lat >= 10.3900 && lat < 10.4000 && lon >= -75.5000 && lon < -75.4900) return "SAN FERNANDO";
        if (lat >= 10.3950 && lat < 10.4050 && lon >= -75.4900 && lon < -75.4800) return "TERNERA";

        // 8. ZONA SURORIENTAL
        if (lat >= 10.4100 && lat < 10.4250 && lon >= -75.5200 && lon < -75.5100) return "LA ESPERANZA";
        if (lat >= 10.4100 && lat < 10.4250 && lon >= -75.5100 && lon < -75.5000) return "OLAYA HERRERA";
        if (lat >= 10.4100 && lat < 10.4200 && lon >= -75.5000 && lon < -75.4900) return "EL POZÓN";

        return "VÍA PÚBLICA / TRANSITO";
    }
}
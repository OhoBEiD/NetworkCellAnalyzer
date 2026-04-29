package com.example.networkcellanalyzer.cell;

/** Maps a UMTS UARFCN-DL to a UTRA band. 3GPP TS 25.101. */
public final class UmtsBands {
    private UmtsBands() {}

    public static String fromUarfcn(int uarfcn) {
        if (uarfcn == Integer.MAX_VALUE || uarfcn < 0) return null;
        if (uarfcn >= 10562 && uarfcn <= 10838) return "Band 1 (2100MHz)";
        if (uarfcn >=  9662 && uarfcn <=  9938) return "Band 2 (1900MHz)";
        if (uarfcn >=  1162 && uarfcn <=  1513) return "Band 3 (1800MHz)";
        if (uarfcn >=  1537 && uarfcn <=  1738) return "Band 4 (AWS)";
        if (uarfcn >=  4357 && uarfcn <=  4458) return "Band 5 (850MHz)";
        if (uarfcn >=  4387 && uarfcn <=  4413) return "Band 6 (UMTS 850)";
        if (uarfcn >=  2237 && uarfcn <=  2563) return "Band 7 (2600MHz)";
        if (uarfcn >=  2937 && uarfcn <=  3088) return "Band 8 (900MHz)";
        if (uarfcn >=  9237 && uarfcn <=  9387) return "Band 9 (1800MHz)";
        if (uarfcn >=  3112 && uarfcn <=  3388) return "Band 10 (AWS-extended)";
        return "UARFCN " + uarfcn;
    }
}

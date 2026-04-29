package com.example.networkcellanalyzer.cell;

/** Coarse NR-ARFCN → band. 3GPP TS 38.104. */
public final class NrBands {
    private NrBands() {}

    public static String fromNrarfcn(int nrarfcn) {
        if (nrarfcn == Integer.MAX_VALUE || nrarfcn < 0) return null;
        if (nrarfcn >= 422000 && nrarfcn <= 434000) return "n1 (2100MHz)";
        if (nrarfcn >= 386000 && nrarfcn <= 398000) return "n2 (1900MHz)";
        if (nrarfcn >= 361000 && nrarfcn <= 376000) return "n3 (1800MHz)";
        if (nrarfcn >= 173800 && nrarfcn <= 178800) return "n5 (850MHz)";
        if (nrarfcn >= 524000 && nrarfcn <= 538000) return "n7 (2600MHz)";
        if (nrarfcn >= 185000 && nrarfcn <= 192000) return "n8 (900MHz)";
        if (nrarfcn >= 145800 && nrarfcn <= 149200) return "n12 (700MHz)";
        if (nrarfcn >= 158200 && nrarfcn <= 164200) return "n20 (800MHz)";
        if (nrarfcn >= 151600 && nrarfcn <= 160600) return "n28 (700MHz)";
        if (nrarfcn >= 470000 && nrarfcn <= 472000) return "n38 (2600MHz TDD)";
        if (nrarfcn >= 514000 && nrarfcn <= 524000) return "n41 (2500MHz TDD)";
        if (nrarfcn >= 620000 && nrarfcn <= 680000) return "n77 (3700MHz TDD)";
        if (nrarfcn >= 620000 && nrarfcn <= 653333) return "n78 (3500MHz TDD)";
        if (nrarfcn >= 693334 && nrarfcn <= 733333) return "n79 (4700MHz TDD)";
        return "NR-ARFCN " + nrarfcn;
    }
}

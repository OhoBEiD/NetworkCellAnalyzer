package com.example.networkcellanalyzer.cell;

/** Maps an LTE EARFCN (downlink) to the band number / common name. 3GPP TS 36.101 v17. */
public final class LteBands {
    private LteBands() {}

    public static String fromEarfcn(int earfcn) {
        if (earfcn == Integer.MAX_VALUE || earfcn < 0) return null;
        if (earfcn <=   599) return "Band 1 (2100MHz)";
        if (earfcn <=  1199) return "Band 2 (1900MHz)";
        if (earfcn <=  1949) return "Band 3 (1800MHz)";
        if (earfcn <=  2399) return "Band 4 (AWS)";
        if (earfcn <=  2649) return "Band 5 (850MHz)";
        if (earfcn <=  2749) return "Band 6 (UMTS only)";
        if (earfcn <=  3449) return "Band 7 (2600MHz)";
        if (earfcn <=  3799) return "Band 8 (900MHz)";
        if (earfcn <=  4149) return "Band 9 (1800MHz)";
        if (earfcn <=  4749) return "Band 10 (AWS-extended)";
        if (earfcn <=  4949) return "Band 11 (1500MHz)";
        if (earfcn <=  5179) return "Band 12 (700MHz)";
        if (earfcn <=  5279) return "Band 13 (700MHz)";
        if (earfcn <=  5379) return "Band 14 (700MHz)";
        if (earfcn <=  5849) return "Band 17 (700MHz)";
        if (earfcn <=  6149) return "Band 18 (800MHz)";
        if (earfcn <=  6449) return "Band 19 (800MHz)";
        if (earfcn <=  6599) return "Band 20 (800MHz)";
        if (earfcn <=  7399) return "Band 21 (1500MHz)";
        if (earfcn <=  7699) return "Band 22 (3500MHz)";
        if (earfcn <=  8039) return "Band 24 (1600MHz)";
        if (earfcn <=  8689) return "Band 25 (1900MHz)";
        if (earfcn <=  9039) return "Band 26 (850MHz)";
        if (earfcn <=  9209) return "Band 27 (800MHz)";
        if (earfcn <=  9659) return "Band 28 (700MHz)";
        if (earfcn <=  9769) return "Band 29 (700MHz)";
        if (earfcn <=  9869) return "Band 30 (2300MHz)";
        if (earfcn <=  9919) return "Band 31 (450MHz)";
        if (earfcn <= 10359) return "Band 32 (1500MHz)";
        if (earfcn <= 36349) return "Band 33 (1900MHz TDD)";
        if (earfcn <= 36949) return "Band 38 (2600MHz TDD)";
        if (earfcn <= 37549) return "Band 39 (1900MHz TDD)";
        if (earfcn <= 39649) return "Band 40 (2300MHz TDD)";
        if (earfcn <= 41589) return "Band 41 (2500MHz TDD)";
        if (earfcn <= 43589) return "Band 42 (3500MHz TDD)";
        if (earfcn <= 45589) return "Band 43 (3700MHz TDD)";
        return "Band ? (EARFCN " + earfcn + ")";
    }
}

package com.example.networkcellanalyzer.cell;

/** Maps a GSM ARFCN to a band. 3GPP TS 45.005. */
public final class GsmBands {
    private GsmBands() {}

    public static String fromArfcn(int arfcn) {
        if (arfcn == Integer.MAX_VALUE || arfcn < 0) return null;
        if (arfcn >=   0 && arfcn <= 124)  return "GSM 900";
        if (arfcn >= 128 && arfcn <= 251)  return "GSM 850";
        if (arfcn >= 512 && arfcn <= 810)  return "DCS 1800";
        if (arfcn >= 811 && arfcn <= 885)  return "PCS 1900";
        if (arfcn >= 955 && arfcn <= 1023) return "GSM 900 (extended)";
        return "ARFCN " + arfcn;
    }
}

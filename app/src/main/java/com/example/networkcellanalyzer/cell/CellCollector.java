package com.example.networkcellanalyzer.cell;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.telephony.CellIdentityGsm;
import android.telephony.CellIdentityLte;
import android.telephony.CellIdentityNr;
import android.telephony.CellIdentityWcdma;
import android.telephony.CellInfo;
import android.telephony.CellInfoGsm;
import android.telephony.CellInfoLte;
import android.telephony.CellInfoNr;
import android.telephony.CellInfoWcdma;
import android.telephony.CellSignalStrengthLte;
import android.telephony.CellSignalStrengthNr;
import android.telephony.TelephonyManager;

import androidx.core.content.ContextCompat;

import com.example.networkcellanalyzer.api.model.CellSampleDto;
import com.example.networkcellanalyzer.util.Iso8601;

import java.util.Date;
import java.util.List;

/**
 * Reads the serving cell from the TelephonyManager and packages it as a CellSampleDto.
 * Pulls operator, network type, signal strength, SINR/SNR, frequency band, cell id.
 */
public final class CellCollector {

    private final Context context;

    public CellCollector(Context context) {
        this.context = context.getApplicationContext();
    }

    public CellSampleDto collect() {
        CellSampleDto dto = new CellSampleDto();
        dto.sampleTime = Iso8601.format(new Date());

        TelephonyManager tm = (TelephonyManager) context.getSystemService(Context.TELEPHONY_SERVICE);
        if (tm == null) {
            dto.networkType = "Unknown";
            return dto;
        }

        try {
            String name = tm.getNetworkOperatorName();
            if (name != null && !name.isEmpty()) dto.operator = name;
        } catch (Exception ignored) {}

        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            dto.networkType = "Unknown";
            return dto;
        }

        try {
            List<CellInfo> list = tm.getAllCellInfo();
            if (list == null || list.isEmpty()) {
                dto.networkType = "Unknown";
                return dto;
            }
            CellInfo registered = pickRegistered(list);
            populateFromCellInfo(dto, registered);
        } catch (SecurityException e) {
            dto.networkType = "Unknown";
        }
        return dto;
    }

    private CellInfo pickRegistered(List<CellInfo> list) {
        for (CellInfo info : list) {
            if (info.isRegistered()) return info;
        }
        return list.get(0);
    }

    private void populateFromCellInfo(CellSampleDto dto, CellInfo info) {
        if (info instanceof CellInfoLte) {
            dto.networkType = "4G";
            CellInfoLte lte = (CellInfoLte) info;
            CellSignalStrengthLte s = lte.getCellSignalStrength();
            dto.signalDbm = s.getDbm();
            int sinr = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                    ? s.getRssnr() : Integer.MAX_VALUE;
            if (sinr != Integer.MAX_VALUE) dto.sinrDb = (double) sinr;

            CellIdentityLte id = lte.getCellIdentity();
            int ci = id.getCi();
            if (ci != Integer.MAX_VALUE) dto.cellId = String.valueOf(ci);
            int earfcn = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N
                    ? id.getEarfcn() : Integer.MAX_VALUE;
            dto.frequencyBand = LteBands.fromEarfcn(earfcn);

        } else if (info instanceof CellInfoWcdma) {
            dto.networkType = "3G";
            CellInfoWcdma w = (CellInfoWcdma) info;
            dto.signalDbm = w.getCellSignalStrength().getDbm();
            CellIdentityWcdma id = w.getCellIdentity();
            int cid = id.getCid();
            if (cid != Integer.MAX_VALUE) dto.cellId = String.valueOf(cid);
            int uarfcn = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N
                    ? id.getUarfcn() : Integer.MAX_VALUE;
            dto.frequencyBand = UmtsBands.fromUarfcn(uarfcn);

        } else if (info instanceof CellInfoGsm) {
            dto.networkType = "2G";
            CellInfoGsm g = (CellInfoGsm) info;
            dto.signalDbm = g.getCellSignalStrength().getDbm();
            CellIdentityGsm id = g.getCellIdentity();
            int cid = id.getCid();
            if (cid != Integer.MAX_VALUE) dto.cellId = String.valueOf(cid);
            int arfcn = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N
                    ? id.getArfcn() : Integer.MAX_VALUE;
            dto.frequencyBand = GsmBands.fromArfcn(arfcn);

        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && info instanceof CellInfoNr) {
            dto.networkType = "5G";
            CellInfoNr nr = (CellInfoNr) info;
            CellSignalStrengthNr s = (CellSignalStrengthNr) nr.getCellSignalStrength();
            dto.signalDbm = s.getDbm();
            int sinr = s.getSsSinr();
            if (sinr != Integer.MAX_VALUE) dto.sinrDb = (double) sinr;

            CellIdentityNr id = (CellIdentityNr) nr.getCellIdentity();
            long nci = id.getNci();
            if (nci != Long.MAX_VALUE) dto.cellId = String.valueOf(nci);
            int nrarfcn = id.getNrarfcn();
            dto.frequencyBand = NrBands.fromNrarfcn(nrarfcn);

        } else {
            dto.networkType = "Unknown";
        }
    }
}

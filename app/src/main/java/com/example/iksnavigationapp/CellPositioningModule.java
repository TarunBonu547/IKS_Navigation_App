package com.example.iksnavigationapp;

import android.content.Context;
import android.os.Build;
import android.telephony.CellInfo;
import android.telephony.CellInfoGsm;
import android.telephony.CellInfoLte;
import android.telephony.CellInfoWcdma;
import android.telephony.PhoneStateListener;
import android.telephony.TelephonyCallback;
import android.telephony.TelephonyManager;
import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;
import org.mapsforge.core.model.LatLong;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * CellPositioningModule - GPS-Independent Terrestrial Locator
 * Uses Cell Tower IDs (LAC/CID) to determine position via local database.
 */
public class CellPositioningModule {
    
    public interface OnTowerLocationChanged {
        void onLocationDetected(LatLong location, String debugInfo);
    }

    private final Context context;
    private final TelephonyManager telephonyManager;
    private final OnTowerLocationChanged listener;
    private final Executor executor = Executors.newSingleThreadExecutor();
    private int lastCid = -1;
    private TelephonyCallback modernCallback;
    private PhoneStateListener legacyListener;

    public CellPositioningModule(Context context, OnTowerLocationChanged listener) {
        this.context = context;
        this.listener = listener;
        this.telephonyManager = (TelephonyManager) context.getSystemService(Context.TELEPHONY_SERVICE);
    }

    public void startMonitoring() {
        if (telephonyManager == null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            registerModernCallback();
        } else {
            registerLegacyListener();
        }
        // Initial scan
        updateLocationFromTower();
    }

    @RequiresApi(api = Build.VERSION_CODES.S)
    private void registerModernCallback() {
        if (modernCallback != null) return;
        modernCallback = new CellInfoCallback();
        telephonyManager.registerTelephonyCallback(executor, modernCallback);
    }

    @RequiresApi(api = Build.VERSION_CODES.S)
    private class CellInfoCallback extends TelephonyCallback implements TelephonyCallback.CellInfoListener {
        @Override
        public void onCellInfoChanged(@NonNull List<CellInfo> cellInfo) {
            processCellInfo(cellInfo);
        }
    }

    @SuppressWarnings("deprecation")
    private void registerLegacyListener() {
        if (legacyListener != null) return;
        legacyListener = new PhoneStateListener() {
            @Override
            public void onCellInfoChanged(List<CellInfo> cellInfo) {
                processCellInfo(cellInfo);
            }
        };
        telephonyManager.listen(legacyListener, PhoneStateListener.LISTEN_CELL_INFO);
    }

    public void stopMonitoring() {
        if (telephonyManager == null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (modernCallback != null) {
                telephonyManager.unregisterTelephonyCallback(modernCallback);
                modernCallback = null;
            }
        } else if (legacyListener != null) {
            telephonyManager.listen(legacyListener, PhoneStateListener.LISTEN_NONE);
            legacyListener = null;
        }
    }

    /**
     * Core logic to extract LAC/CID and snap to database location.
     */
    public void updateLocationFromTower() {
        try {
            if (telephonyManager == null) return;
            List<CellInfo> cellInfoList = telephonyManager.getAllCellInfo();
            processCellInfo(cellInfoList);
        } catch (SecurityException ignored) {}
    }

    private void processCellInfo(List<CellInfo> cellInfoList) {
        if (cellInfoList == null || cellInfoList.isEmpty()) return;

        for (CellInfo info : cellInfoList) {
            if (info.isRegistered()) {
                int mcc = -1, mnc = -1, lac = -1, cid = -1;
                String type = "Unknown";

                if (info instanceof CellInfoLte) {
                    CellInfoLte lte = (CellInfoLte) info;
                    mcc = lte.getCellIdentity().getMcc();
                    mnc = lte.getCellIdentity().getMnc();
                    lac = lte.getCellIdentity().getTac();
                    cid = lte.getCellIdentity().getCi();
                    type = "LTE";
                } else if (info instanceof CellInfoGsm) {
                    CellInfoGsm gsm = (CellInfoGsm) info;
                    mcc = gsm.getCellIdentity().getMcc();
                    mnc = gsm.getCellIdentity().getMnc();
                    lac = gsm.getCellIdentity().getLac();
                    cid = gsm.getCellIdentity().getCid();
                    type = "GSM";
                } else if (info instanceof CellInfoWcdma) {
                    CellInfoWcdma wcdma = (CellInfoWcdma) info;
                    mcc = wcdma.getCellIdentity().getMcc();
                    mnc = wcdma.getCellIdentity().getMnc();
                    lac = wcdma.getCellIdentity().getLac();
                    cid = wcdma.getCellIdentity().getCid();
                    type = "WCDMA";
                }

                // Snap logic: only update if CID changed and exists in DB
                if (cid != -1 && cid != lastCid && cid != Integer.MAX_VALUE) {
                    lastCid = cid;
                    LatLong pos = TowerRepository.getInstance().getTowerLocation(mcc, mnc, lac, cid);
                    if (pos != null) {
                        listener.onLocationDetected(pos, type + " CID:" + cid + " LAC:" + lac);
                    }
                }
                break; // Only use the primary registered cell
            }
        }
    }
}

package com.example.idreader;

import android.util.Log;

import com.lckj.lcidcard.factory.LcFactory;
import com.lckj.lcidcard.factory.lcinterface.ILcIdCardProduct;
import com.zkteco.android.biometric.core.device.ParameterHelper;
import com.zkteco.android.biometric.core.device.TransportType;
import com.zkteco.android.biometric.core.utils.LogHelper;
import com.zkteco.android.biometric.module.idcard.IDCardReader;
import com.zkteco.android.biometric.module.idcard.IDCardReaderFactory;
import com.zkteco.android.biometric.module.idcard.exception.IDCardReaderException;

import java.util.HashMap;
import java.util.Map;

public class DeviceManager {
    private static final String TAG = "DeviceManager";
    private static DeviceManager instance;

    private IDCardReader idCardReader;
    private boolean isConnected = false;
    private final int idBaudRate = 115200;
    private ILcIdCardProduct product;

    private DeviceManager() {
        // 私有构造函数
    }

    public static synchronized DeviceManager getInstance() {
        if (instance == null) {
            instance = new DeviceManager();
        }
        return instance;
    }

    /**
     * 初始化并上电设备
     */
    public void initializeDevice() {
        if (product == null) {
            product = LcFactory.createProduct();
            product.power("1");
        }
    }

    /**
     * 打开设备连接
     */
    public boolean openDevice() {
        if (isConnected) {
            return true;
        }

        try {
            if (product == null) {
                initializeDevice();
            }

            LogHelper.setLevel(Log.VERBOSE);
            Map<String, Object> idParams = new HashMap<>();
            idParams.put(ParameterHelper.PARAM_SERIAL_SERIALNAME, product.getIdSerialName());
            idParams.put(ParameterHelper.PARAM_SERIAL_BAUDRATE, idBaudRate);

            idCardReader = IDCardReaderFactory.createIDCardReader(null, TransportType.SERIALPORT, idParams);

            if (idCardReader != null) {
                idCardReader.open(0);
                Thread.sleep(100);

                if (idCardReader.getStatus(0)) {
                    isConnected = true;
                    return true;
                }
            }
        } catch (IDCardReaderException e) {
            Log.e(TAG, "Failed to open device", e);
        } catch (InterruptedException e) {
            Log.e(TAG, "Thread interrupted", e);
            Thread.currentThread().interrupt();
        }
        return false;
    }

    /**
     * 关闭设备连接
     */
    public void closeDevice() {
        try {
            if (idCardReader != null) {
                idCardReader.close(0);
                isConnected = false;
            }
        } catch (IDCardReaderException e) {
            Log.e(TAG, "Failed to close device", e);
        }
    }

    /**
     * 获取设备读卡器实例
     */
    public IDCardReader getIDCardReader() {
        return idCardReader;
    }

    /**
     * 检查设备是否已连接
     */
    public boolean isConnected() {
        return isConnected && idCardReader != null;
    }

    /**
     * 设备断电
     */
    public void powerOffDevice() {
        if (product != null) {
            product.power("0");
        }
    }

    /**
     * 寻卡和选卡操作
     */
    public boolean authenticate() {
        try {
            if (idCardReader != null) {
                idCardReader.findCard(0);
                idCardReader.selectCard(0);
                return true;
            }
        } catch (IDCardReaderException e) {
            Log.e(TAG, "Authentication failed", e);
        }
        return false;
    }
}

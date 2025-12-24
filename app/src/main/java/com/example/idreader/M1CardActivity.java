package com.example.idreader;

import android.content.Intent;
import android.media.MediaPlayer;
import android.os.AsyncTask;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import com.example.idreader.util.ToastUtils;
import com.lckj.lcidcard.factory.lcinterface.ILcIdCardProduct;
import com.zkteco.android.biometric.core.device.ParameterHelper;
import com.zkteco.android.biometric.core.device.TransportType;
import com.zkteco.android.biometric.core.utils.LogHelper;
import com.zkteco.android.biometric.module.idcard.IDCardReader;
import com.zkteco.android.biometric.module.idcard.IDCardReaderFactory;
import com.zkteco.android.biometric.module.idcard.exception.IDCardReaderException;

import java.util.HashMap;
import java.util.Map;

public class M1CardActivity extends BaseActivity implements View.OnClickListener {
    private static final String TAG = "M1CardActivity";
    private Button buttonReadCard, buttonWriteCard, buttonExit;
    private EditText editTextSector, editTextBlock, editTextData;
    private TextView textViewCardInfo, textViewStatus;

    private boolean bOpen = false;
    private MediaPlayer player;

    // SDK接口相关变量
    private IDCardReader idCardReader; // 假设这是您的SDK读写器对象
    private byte[] defaultKey = {(byte)0xFF, (byte)0xFF, (byte)0xFF, (byte)0xFF, (byte)0xFF, (byte)0xFF};

    private final int idBaudRate = 115200;
    ILcIdCardProduct product;

    // 在类成员变量中添加
    private Button buttonCycleReadM1, buttonStopCycleM1;
    private MyM1Task myM1Task;
    private boolean isReadingM1 = false;

    private DeviceManager deviceManager;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentLayout(R.layout.activity_m1_card);
        setTitle("M1 Card Reader");
        setToolBarMenuOnclick(null);

        // 获取设备管理器实例
        deviceManager = DeviceManager.getInstance();

//        product = LcFactory.createProduct();
//        product.power("1");//上电

        initView();
        openMifareReader();
    }

    private void initView() {
        player = MediaPlayer.create(this, R.raw.success);

        buttonReadCard = findViewById(R.id.button_read_m1);
        buttonWriteCard = findViewById(R.id.button_write_m1);
        buttonExit = findViewById(R.id.button_exit_m1);

        // 添加读取卡号按钮
        Button buttonReadCardNumber = findViewById(R.id.button_read_card_number);

        // 添加循环读取按钮
        buttonCycleReadM1 = findViewById(R.id.button_cycle_read_m1);
        buttonStopCycleM1 = findViewById(R.id.button_stop_cycle_m1);

        editTextSector = findViewById(R.id.edit_sector);
        editTextBlock = findViewById(R.id.edit_block);
        editTextData = findViewById(R.id.edit_data);

        textViewCardInfo = findViewById(R.id.text_m1_info);
        textViewStatus = findViewById(R.id.text_m1_status);

        buttonReadCard.setOnClickListener(this);
        buttonWriteCard.setOnClickListener(this);
        buttonExit.setOnClickListener(this);

        buttonReadCardNumber.setOnClickListener(this); // 添加监听器

        // 添加循环读取按钮监听
        buttonCycleReadM1.setOnClickListener(this);
        buttonStopCycleM1.setOnClickListener(this);

        // 初始化停止按钮为不可用
        buttonCycleReadM1.setEnabled(false);
        buttonStopCycleM1.setEnabled(true);
    }

    public /*synchronized*/ boolean Authenticate() {
        /*try {
            Log.e(TAG, "Authenticate: Starting card detection");

            // 增加重试机制
            int maxRetries = 3;
            for (int i = 0; i < maxRetries; i++) {
                try {
                    Log.e(TAG, "Authenticate: Attempt " + (i + 1) + " - findCard");
                    boolean findResult = idCardReader.findCard(0);
                    Log.e(TAG, "Authenticate: findCard result --> " + findResult);

                    if (findResult) {
                        Log.e(TAG, "Authenticate: Attempt " + (i + 1) + " - selectCard");
                        boolean selectResult = idCardReader.selectCard(0);
                        Log.e(TAG, "Authenticate: selectCard result --> " + selectResult);

                        if (selectResult) {
                            Log.e(TAG, "Authenticate: Card detection successful");
                            return true;
                        }
                    }
                } catch (IDCardReaderException e) {
                    Log.e(TAG, "Authenticate: Attempt " + (i + 1) + " failed", e);
                    if (i < maxRetries - 1) {
                        // 等待一段时间后重试
                        Thread.sleep(100);
                    }
                }
            }

            return false;
        } catch (Exception e) {
            Log.e(TAG, "Authenticate: Unexpected error", e);
            return false;
        }*/
        try {
            Log.e(TAG, "Authenticate: Starting card detection");

            // 使用设备管理器进行认证
            return deviceManager.authenticate();
        } catch (Exception e) {
            Log.e(TAG, "Authenticate: Unexpected error", e);
            return false;
        }
    }


    private class MyM1Task extends AsyncTask<Void, String, Void> {
        private boolean isRunning = true;

        @Override
        protected Void doInBackground(Void... voids) {
            while (isRunning && bOpen && idCardReader != null) {
                try {
                    // 检查是否需要停止任务
                    if (isCancelled() || myM1Task != this) {
                        break;
                    }

                    // 执行M1卡读取
                    readM1CardInLoop();

                    // 短暂休眠避免过度占用CPU
                    Thread.sleep(200);

                } catch (Exception e) {
                    Log.e(TAG, "Error in M1 card reading loop", e);
                    publishProgress("读卡错误: " + e.getMessage());
                }
            }
            return null;
        }

        @Override
        protected void onProgressUpdate(String... values) {
            super.onProgressUpdate(values);
            if (values.length > 0) {
                textViewStatus.setText(values[0]);
                ToastUtils.showToastShort(M1CardActivity.this, values[0]);
            }
        }

        @Override
        protected void onPostExecute(Void aVoid) {
            super.onPostExecute(aVoid);
            resetCycleButtons();
        }

        @Override
        protected void onCancelled() {
            super.onCancelled();
            isRunning = false;
            // 设置读取状态为false
            isReadingM1 = false;
            runOnUiThread(() -> {
                buttonCycleReadM1.setEnabled(false);
                buttonStopCycleM1.setEnabled(true);
            });
            myM1Task = null;
        }

        public void stop() {
            isRunning = false;
        }
    }

    private void readM1CardInLoop() {
        try {
            String sectorStr = editTextSector.getText().toString();
            String blockStr = editTextBlock.getText().toString();

            if (sectorStr.isEmpty() || blockStr.isEmpty()) {
                runOnUiThread(() -> {
                    textViewStatus.setText("请输入扇区和块编号");
                    ToastUtils.showToastShort(M1CardActivity.this, "请输入扇区和块编号");
                });
                return;
            }

            int sector = Integer.parseInt(sectorStr);
            int block = Integer.parseInt(blockStr);

            // 检查扇区和块范围
            if (sector < 0 || sector > 15 || block < 0 || block > 3) {
                // 使用 runOnUiThread 替代 publishProgress
                runOnUiThread(() -> {
                    textViewStatus.setText("扇区(0-15)或块(0-3)编号无效");
                    ToastUtils.showToastShort(M1CardActivity.this, "扇区(0-15)或块(0-3)编号无效");
                });
                return;
            }

            // 计算物理块地址
            int blockAddress = sector * 4 + block;

            // 准备读取数据缓冲区
            byte[] readData = new byte[16];
            byte[] cardNum = new byte[4];

            // 执行读取操作
            boolean success = performM1ReadOperation(0, (byte)0x60, (byte)1, (byte)blockAddress, defaultKey, cardNum, readData);

            if (success) {
                // 显示卡片信息
                StringBuilder cardInfo = new StringBuilder();
                cardInfo.append("卡片ID: ").append(bytesToHex(cardNum)).append("\n");
                cardInfo.append("扇区: ").append(sector).append(", 块: ").append(block).append("\n");
                cardInfo.append("数据: ").append(bytesToHex(readData)).append("\n");
                cardInfo.append("ASCII: ").append(filterPrintableChars(new String(readData))).append("\n");

                runOnUiThread(() -> {
                    textViewStatus.setText("读卡成功");
                    textViewCardInfo.setText(cardInfo.toString());
                    player.start();
                    ToastUtils.showToastShort(M1CardActivity.this, "读卡成功");
                });

            } else {
                runOnUiThread(() -> {
                    textViewStatus.setText("读卡失败");
                    ToastUtils.showToastShort(M1CardActivity.this, "读卡失败");
                });
            }
        } catch (NumberFormatException e) {
            runOnUiThread(() -> {
                textViewStatus.setText("请输入有效的数字");
                ToastUtils.showToastShort(M1CardActivity.this, "请输入有效的数字");
            });
        } catch (Exception e) {
            Log.e(TAG, "Error reading M1 card in loop", e);
            runOnUiThread(() -> {
                textViewStatus.setText("读卡错误: " + e.getMessage());
                ToastUtils.showToastShort(M1CardActivity.this, "读卡错误: " + e.getMessage());
            });
        }
    }

    private void resetCycleButtons() {
        runOnUiThread(() -> {
            // 设置读取状态为false
            isReadingM1 = false;
            buttonCycleReadM1.setEnabled(false);
            buttonStopCycleM1.setEnabled(true);
            myM1Task = null;
        });
    }


    public void OnBnOpen() {
        try {
            // Define output log level
            LogHelper.setLevel(Log.VERBOSE);
            // Start fingerprint sensor
            Map idParams = new HashMap();
            idParams.put(ParameterHelper.PARAM_SERIAL_SERIALNAME, product.getIdSerialName());
            //add log by ljh
            Log.e(TAG, "OnBnOpen: product.getIdSerialName-->"+product.getIdSerialName());
            idParams.put(ParameterHelper.PARAM_SERIAL_BAUDRATE, idBaudRate);
            idCardReader = IDCardReaderFactory.createIDCardReader(this, TransportType.SERIALPORT, idParams);
            if (idCardReader != null) {
                idCardReader.open(0);
                Thread.sleep(100);
                Log.e(TAG, "OnBnOpen: " + idCardReader.getStatus(0) );
                if (idCardReader.getStatus(0)) {
                    textViewStatus.setText(getString(R.string.idreader_state));//就绪
                    bOpen = true;//可以打开
                }
            }
        } catch (IDCardReaderException e) {
            LogHelper.e(getString(R.string.connect_fail) + ": " + e.getErrorCode() + "\n" + getString(R.string.error_info) + ": " + e.getMessage() + "\n" + getString(R.string.error_code) + e.getInternalErrorCode());
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }

    private void openMifareReader() {
        /*try {
            LogHelper.setLevel(Log.VERBOSE);

            textViewStatus.setText("请将M1卡靠近读卡器");
            bOpen = true;
            OnBnOpen();
            ToastUtils.showToastShort(this, "M1卡读卡器准备就绪，请将卡片靠近读卡器");

        } catch (Exception e) {
            Log.e(TAG, "Failed to open M1 card reader", e);
            textViewStatus.setText("连接失败: " + e.getMessage());
            ToastUtils.showToastShort(this, "连接M1卡读卡器失败");
        }*/
        try {
            LogHelper.setLevel(Log.VERBOSE);

            // 检查设备是否已经连接
            if (deviceManager.isConnected()) {
                textViewStatus.setText("M1卡读卡器已就绪，请将卡片靠近读卡器");
                ToastUtils.showToastShort(this, "M1卡读卡器已就绪，请将卡片靠近读卡器");
            } else {
                textViewStatus.setText("设备未连接，请先连接设备");
                ToastUtils.showToastShort(this, "设备未连接，请先连接设备");
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to open M1 card reader", e);
            textViewStatus.setText("连接失败: " + e.getMessage());
            ToastUtils.showToastShort(this, "连接M1卡读卡器失败");
        }
    }

    @Override
    public void onClick(View v) {
        if (v.getId() == R.id.button_read_m1) {
            // 检查是否正在进行循环读取
            readM1CardWithSDK();
        } else if (v.getId() == R.id.button_write_m1) {
            // 检查是否正在进行循环读取
            writeM1CardWithSDK();
        } else if (v.getId() == R.id.button_read_card_number) {
            readM1CardSerialNumber(); // 读取卡片物理卡号
        } else if (v.getId() == R.id.button_cycle_read_m1) {
            startCycleReadM1();
        } else if (v.getId() == R.id.button_stop_cycle_m1) {
            stopCycleReadM1();
        } else if (v.getId() == R.id.button_exit_m1) {
            finish();
        }
    }

    private void startCycleReadM1() {
        if (myM1Task != null) {
            ToastUtils.showToastShort(this, "当前正在执行循环任务，请先停止循环");
            return;
        }

        if (!bOpen || idCardReader == null) {
            ToastUtils.showToastShort(this, "请先将M1卡靠近读卡器");
            return;
        }

        // 设置读取状态为true
        isReadingM1 = true;
        buttonCycleReadM1.setEnabled(false);
        buttonStopCycleM1.setEnabled(true);

        myM1Task = new MyM1Task();
        myM1Task.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
    }

    private void stopCycleReadM1() {
        if (myM1Task != null) {
            myM1Task.stop();
            myM1Task.cancel(true);
            myM1Task = null;
        }

        // 设置读取状态为false
        isReadingM1 = false;
        buttonCycleReadM1.setEnabled(false);
        buttonStopCycleM1.setEnabled(true);
    }

    /**
     * 使用MF_GET_SNR方法获取M1卡号
     */
    private boolean getM1CardNumber(int index, byte mode, byte halt, byte[] cardNum) {
        try {

            // 确保cardNum缓冲区大小正确
            if (cardNum.length < 4) {
                Log.e(TAG, "getM1CardNumber: Invalid cardNum buffer size");
                return false;
            }
            // 先进行认证
            Log.e(TAG, "getM1CardNumber: Calling Authenticate");
            if (!Authenticate()) {
                Log.e(TAG, "getM1CardNumber: Authentication failed");
                return false;
            }

            Log.e(TAG, "getM1CardNumber: Calling MF_GET_SNR with mode=" + mode + ", halt=" + halt);

            IDCardReader reader = deviceManager.getIDCardReader();
            if (reader != null){
                boolean result = idCardReader.MF_GET_SNR(index, mode, halt, cardNum);
                Log.e(TAG, "getM1CardNumber: MF_GET_SNR result --> " + result);

                if (result) {
                    Log.e(TAG, "getM1CardNumber: Card number retrieved - " + bytesToHex(cardNum));
                    long cardNumber = convertBytesToCardNumber(cardNum);
                    Log.e(TAG, "getM1CardNumber: Decimal card number - " + cardNumber);
                }
                return result;
            }
        } catch (Exception e) {
            Log.e(TAG, "Error getting M1 card number", e);
        }
        return false;
    }

    /**
     * 将4字节缓冲区转换为十进制卡号（小端序）
     */
    private long convertBytesToCardNumber(byte[] cardNumBytes) {
        if (cardNumBytes.length < 4) {
            return 0;
        }

        // 按小端序组合字节
        long cardNumber = (cardNumBytes[0] & 0xFFL) |
                ((cardNumBytes[1] & 0xFFL) << 8) |
                ((cardNumBytes[2] & 0xFFL) << 16) |
                ((cardNumBytes[3] & 0xFFL) << 24);

        return cardNumber;
    }


    /**
     * 执行完整的M1卡读取操作流程（修改版）
     */
    private boolean performM1ReadOperation(int index, byte mode, byte blockCount, byte startAddress,
                                           byte[] key, byte[] cardNum, byte[] dataCard) {
        try {
            // 检查设备状态
            if (!idCardReader.getStatus(index)) {
                Log.w(TAG, "Device status check failed, trying to reopen");
                idCardReader.open(index);
                Thread.sleep(100);

                if (!idCardReader.getStatus(index)) {
                    Log.e(TAG, "Device still not ready after reopen");
                    return false;
                }
            }

            // 增加延时确保设备稳定
            Thread.sleep(50);

            // 验证参数范围
            if (startAddress < 0 || startAddress > 63) {
                Log.e(TAG, "Invalid startAddress: " + startAddress + ", should be 0-63");
                return false;
            }

            if (blockCount < 1 || blockCount > 4) {
                Log.w(TAG, "Invalid blockCount: " + blockCount + ", setting to 1");
                blockCount = 1;
            }

            // 确保不会超出块地址范围
            if (startAddress + blockCount > 64) {
                Log.e(TAG, "Block range exceeds maximum address (63)");
                return false;
            }

            // 先获取卡号
            byte[] currentCardNum = new byte[4];
            boolean cardFound = getM1CardNumber(index, (byte)0x26, (byte)0x00, currentCardNum);
            if (!cardFound) {
                Log.e(TAG, "Failed to get card number");
                return false;
            }

            // 将获取到的卡号复制到传入的cardNum数组中
            System.arraycopy(currentCardNum, 0, cardNum, 0, Math.min(4, cardNum.length));

            // 尝试读取操作
            boolean result = false;
            int maxRetries = 3;

            for (int attempt = 0; attempt < maxRetries; attempt++) {
                try {
                    // 确保传入的参数类型正确
                    result = idCardReader.MF_Read(
                            index,           // int index
                            mode,            // byte mode
                            blockCount,      // byte blockCount
                            startAddress,    // byte startAddress
                            key,             // byte[] key
                            cardNum,         // byte[] cardNum
                            dataCard         // byte[] dataCard
                    );
                    if (result) {
                        break;
                    }
                    Thread.sleep(100);
                } catch (Exception e) {
                    Log.w(TAG, "Read attempt " + (attempt + 1) + " failed: " + e.getMessage());
                    if (attempt == maxRetries - 1) {
                        throw e;
                    }
                }
            }

            return result;
        } catch (Exception e) {
            Log.e(TAG, "Error in performM1ReadOperation", e);
            return false;
        }
    }


    /**
     * 使用SDK接口读取M1卡
     */
    private void readM1CardWithSDK() {
        // 检查设备是否已连接
        if (!deviceManager.isConnected()) {
            ToastUtils.showToastShort(this, "设备未连接");
            return;
        }

        String sectorStr = editTextSector.getText().toString();
        String blockStr = editTextBlock.getText().toString();

        if (sectorStr.isEmpty() || blockStr.isEmpty()) {
            ToastUtils.showToastShort(this, "请输入扇区和块编号");
            return;
        }

        try {
            int sector = Integer.parseInt(sectorStr);
            int block = Integer.parseInt(blockStr);

            // 检查扇区和块范围
            if (sector < 0 || sector > 15 || block < 0 || block > 3) {
                ToastUtils.showToastShort(this, "扇区(0-15)或块(0-3)编号无效");
                return;
            }

            // 计算物理块地址
            int blockAddress = sector * 4 + block;

            // 参考 MainActivity 中的参数配置
            byte mode = 0x60; // 使用 KEYA 进行验证
            byte blockCount = 1;
            byte[] key = defaultKey; // 使用默认密钥
            byte[] cardNum = new byte[4];
            byte[] cardData = new byte[16];

            // 使用设备管理器获取读卡器实例并执行读取操作
            IDCardReader reader = deviceManager.getIDCardReader();

            if (reader != null) {
                boolean result = reader.MF_Read(0, mode, blockCount, (byte)blockAddress, key, cardNum, cardData);

                if (result) {
                    // 显示卡片信息
                    StringBuilder cardInfo = new StringBuilder();
                    cardInfo.append("卡片ID: ").append(bytesToHex(cardNum)).append("\n");
                    cardInfo.append("扇区: ").append(sector).append(", 块: ").append(block).append("\n");
                    cardInfo.append("数据: ").append(bytesToHex(cardData)).append("\n");

                    textViewCardInfo.setText(cardInfo.toString());
                    player.start();
                    textViewStatus.setText("读卡成功");
                    ToastUtils.showToastShort(this, "读卡成功");
                } else {
                    textViewStatus.setText("读卡失败");
                    ToastUtils.showToastShort(this, "读卡失败");
                }
            }
        } catch (NumberFormatException e) {
            ToastUtils.showToastShort(this, "请输入有效的数字");
        } catch (Exception e) {
            Log.e(TAG, "Error reading M1 card", e);
            textViewStatus.setText("读卡错误: " + e.getMessage());
            ToastUtils.showToastShort(this, "读卡错误: " + e.getMessage());
        }
    }

    private void readM1CardSerialNumber() {
        if (!bOpen || idCardReader == null) {
            ToastUtils.showToastShort(this, "请先将M1卡靠近读卡器");
            return;
        }

        try {
            // 参考 MainActivity 中的参数配置
            byte mode = 0x26; // Request All
            byte halt = 0x00; // 不休眠

            // 获取十六进制格式的卡号
            String snrHex = idCardReader.MF_GET_SNR_HEX(0, mode, halt);

            // 显示卡片信息
            StringBuilder cardInfo = new StringBuilder();
            cardInfo.append("卡片物理卡号(HEX): ").append(snrHex).append("\n");

            textViewCardInfo.setText(cardInfo.toString());
            player.start();
            textViewStatus.setText("读取卡号成功");
            ToastUtils.showToastShort(this, "读取卡号成功");

        } catch (Exception e) {
            Log.e(TAG, "Error reading M1 card serial number", e);
            textViewStatus.setText("读取卡号错误: " + e.getMessage());
            ToastUtils.showToastShort(this, "读取卡号错误: " + e.getMessage());
        }
    }


    /**
     * 使用SDK接口写入M1卡
     */
    /**
     * 写入M1卡
     */
    private void writeM1CardWithSDK() {
        // 检查设备是否已连接
        if (!deviceManager.isConnected()) {
            ToastUtils.showToastShort(this, "设备未连接");
            return;
        }

        String sectorStr = editTextSector.getText().toString();
        String blockStr = editTextBlock.getText().toString();
        String dataStr = editTextData.getText().toString();

        if (sectorStr.isEmpty() || blockStr.isEmpty() || dataStr.isEmpty()) {
            ToastUtils.showToastShort(this, "请输入扇区、块和数据");
            return;
        }

        try {
            int sector = Integer.parseInt(sectorStr);
            int block = Integer.parseInt(blockStr);

            // 检查扇区和块范围
            if (sector < 0 || sector > 15 || block < 0 || block > 3) {
                ToastUtils.showToastShort(this, "扇区(0-15)或块(0-3)编号无效");
                return;
            }

            // 检查是否是密码块（每个扇区的第3块是密码块）
            if (block % 4 == 3) {
                ToastUtils.showToastShort(this, "不能写入密码块");
                return;
            }

            // 计算物理块地址
            int blockAddress = sector * 4 + block;

            // 验证数据格式
            if (dataStr == null || dataStr.length() != 32) {
                ToastUtils.showToastShort(this, "请输入32个十六进制字符(16字节)的数据！");
                return;
            }

            // 转换密钥和数据
            byte[] key = defaultKey; // 使用默认密钥
            byte[] data = hexToByte(dataStr);
            byte[] cardNum = new byte[4];

            // 参考 MainActivity 中的参数配置
            byte mode = 0x01; // 使用 KEYA 进行验证
            byte blockCount = 1;

            IDCardReader reader = deviceManager.getIDCardReader();
            if (reader != null){
                // 执行写入操作
                boolean ret = idCardReader.MF_Write(0, mode, blockCount, (byte)blockAddress, key, data, cardNum);

                if (ret) {
                    textViewCardInfo.setText("写入数据到扇区 " + sector + ", 块 " + block + " 成功");
                    player.start();
                    textViewStatus.setText("写卡成功");
                    ToastUtils.showToastShort(this, "写卡成功");
                } else {
                    textViewStatus.setText("写卡失败");
                    ToastUtils.showToastShort(this, "写卡失败");
                }
            }
        } catch (NumberFormatException e) {
            ToastUtils.showToastShort(this, "请输入有效的数字");
        } catch (Exception e) {
            Log.e(TAG, "Error writing M1 card", e);
            textViewStatus.setText("写卡错误: " + e.getMessage());
            ToastUtils.showToastShort(this, "写卡错误: " + e.getMessage());
        }
    }

    public static byte[] hexToByte(String hex){
        int m = 0, n = 0;
        int byteLen = hex.length() / 2; // 每两个字符描述一个字节
        byte[] ret = new byte[byteLen];
        for (int i = 0; i < byteLen; i++) {
            m = i * 2 + 1;
            n = m + 1;
            int intVal = Integer.decode("0x" + hex.substring(i * 2, m) + hex.substring(m, n));
            ret[i] = Byte.valueOf((byte)intVal);
        }
        return ret;
    }

    private String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02X", b));
        }
        return sb.toString();
    }

    private byte[] hexStringToByteArray(String s) {
        int len = s.length();
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte) ((Character.digit(s.charAt(i), 16) << 4)
                    + Character.digit(s.charAt(i+1), 16));
        }
        return data;
    }

    /**
     * 过滤可打印字符
     */
    private String filterPrintableChars(String input) {
        if (input == null) return "";

        StringBuilder sb = new StringBuilder();
        for (char c : input.toCharArray()) {
            if (c >= 32 && c <= 126) { // 可打印ASCII字符范围
                sb.append(c);
            } else {
                sb.append('.'); // 用点代替不可打印字符
            }
        }
        return sb.toString().trim();
    }

    @Override
    protected void onResume() {
        super.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        // 停止循环读取任务
        stopCycleReadM1();
        if (textViewStatus != null) {
            textViewStatus.setText("M1读卡器已关闭");
        }
    }
}

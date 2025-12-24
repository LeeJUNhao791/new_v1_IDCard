package com.example.idreader;

import android.content.Intent;
import android.graphics.Bitmap;
import android.media.MediaPlayer;
import android.os.AsyncTask;
import android.os.Bundle;
import android.support.constraint.BuildConfig;
import android.support.v7.widget.Toolbar;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.View.OnClickListener;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import com.example.idreader.util.FileUtils;
import com.example.idreader.util.PowerUtil;
import com.example.idreader.util.TimeUtils;
import com.example.idreader.util.ToastUtils;


import com.lckj.lcidcard.factory.LcFactory;
import com.lckj.lcidcard.factory.lcinterface.ILcIdCardProduct;
import com.zkteco.android.IDReader.IDPhotoHelper;
import com.zkteco.android.IDReader.WLTService;
//import com.zkteco.android.biometric.core.BuildConfig;
import com.zkteco.android.biometric.core.device.ParameterHelper;
import com.zkteco.android.biometric.core.device.TransportType;
import com.zkteco.android.biometric.core.utils.LogHelper;
import com.zkteco.android.biometric.module.idcard.IDCardReader;
import com.zkteco.android.biometric.module.idcard.IDCardReaderFactory;
import com.zkteco.android.biometric.module.idcard.exception.IDCardReaderException;
import com.zkteco.android.biometric.module.idcard.meta.IDCardInfo;


import java.util.ArrayList;


import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;


public class IdReaderActivity extends BaseActivity implements OnClickListener, Toolbar.OnMenuItemClickListener {

    private static final String TAG = "LJH";
    private Button buttonReadCard, buttonExit, buttonCycleReadCard, buttonStopCycle, buttonM1Card; // 添加buttonM1Card
    private TextView textViewName, textViewStatus, textViewUserLife, textViewGrantDept, textViewPIDNo, textViewAddress, textViewBirthday, textViewSex, textViewNation;
    private ImageView imageViewPhoto;

    private IDCardReader idCardReader;

    //    private final String idSerialName = "/dev/ttyS2";//U9000 串口ttyS2,S80 串口ttyS3
    private final int idBaudRate = 115200;
    private boolean bOpen = false;
    private MediaPlayer player;
    private MyTask myTask;
    private TextView tv_time, tv_version, tv_timeCount;
    ILcIdCardProduct product;

    private ExecutorService cardReadExecutor;//线程池

    private DeviceManager deviceManager;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentLayout(R.layout.sdtdemo_main);
        setTitle(getString(R.string.txt_home));//设置标题
        setToolBarMenuOnclick(this);

        //cardReadExecutor = Executors.newSingleThreadExecutor();//初始化线程池

        // 打开模块电

//        product = LcFactory.createProduct();
//        product.power("1");//上电

        // 初始化设备管理器
        deviceManager = DeviceManager.getInstance();
        deviceManager.initializeDevice();

        initView();
        OnBnOpen();
    }

    public void initView() {
        player = MediaPlayer.create(this, R.raw.success);

        buttonExit = (Button) findViewById(R.id.buttonExit);
        buttonReadCard = (Button) findViewById(R.id.buttonReadCard);
        buttonCycleReadCard = (Button) findViewById(R.id.buttonCycleReadCard);
        buttonStopCycle = (Button) findViewById(R.id.buttonStopCycle);
        buttonM1Card = (Button) findViewById(R.id.buttonM1Card); // 添加这一行

        textViewName = (TextView) findViewById(R.id.textViewName);
        textViewSex = (TextView) findViewById(R.id.textViewSex);
        textViewNation = (TextView) findViewById(R.id.textViewNation);
        textViewBirthday = (TextView) findViewById(R.id.textViewBirthday);
        textViewAddress = (TextView) findViewById(R.id.textViewAddress);
        textViewPIDNo = (TextView) findViewById(R.id.textViewPIDNo);
        textViewGrantDept = (TextView) findViewById(R.id.textViewGrantDept);
        textViewUserLife = (TextView) findViewById(R.id.textViewUserLife);
        textViewStatus = (TextView) findViewById(R.id.textViewStatus);
        tv_time = (TextView) findViewById(R.id.tv_time);
        tv_version = (TextView) findViewById(R.id.tv_version);
        //add begin
        tv_timeCount = findViewById(R.id.tv_time_count);

        imageViewPhoto = (ImageView) findViewById(R.id.imageViewPhoto);
        buttonReadCard.setOnClickListener(this);
        buttonExit.setOnClickListener(this);
        buttonCycleReadCard.setOnClickListener(this);
        buttonStopCycle.setOnClickListener(this);
        buttonM1Card.setOnClickListener(this); // 添加这一行

        tv_version.setText("Ver: 1.0.10" );
    }


    @Override
    public void onClick(View view) {
        int id = view.getId();
        if (id == R.id.buttonReadCard) {//单次读卡
            if (myTask != null) {
                ToastUtils.showToastShort(this, getString(R.string.toast_cycle_info));
                return;
            }
            if (TimeUtils.isFastClick()) {
                ToastUtils.showToastShort(this, getString(R.string.toast_operation_info));
            } else {
                if (!bOpen) return;
                try {
                    long startTime = System.currentTimeMillis();
                    Authenticate();
                    IDCardInfo idCardInfo = new IDCardInfo();
                    boolean ret = idCardReader.readCard(0, 1, idCardInfo);
                    int i = 0;
                    if (ret) {
                        ++i;
                        long endTime = System.currentTimeMillis();
                        tv_time.setText((endTime - startTime) + "ms");
                        tv_timeCount.setText(i + "次");
                    }

                    OnBnRead(idCardInfo, ret);

                } catch (IDCardReaderException e) {
                    e.printStackTrace();
                }
            }
        } else if (id == R.id.buttonCycleReadCard) {//循环读卡
            if (myTask != null) {
                ToastUtils.showToastShort(this, getString(R.string.toast_cycle_info));
                return;
            }
            if (myTask == null) {
                this.buttonCycleReadCard.setEnabled(false);
                this.buttonStopCycle.setEnabled(true);
                myTask = new MyTask();
                myTask.execute(0);
                //myTask.executeOnExecutor(cardReadExecutor,0);//将任务交给线程池来实现
            }
        } else if (id == R.id.buttonStopCycle) {//停止循环读卡
            cancelTask();
            tv_timeCount.setText(0 + "次");
        } else if (id == R.id.buttonExit) {//退出
            OnBnClose();
            cancelTask();
            IdReaderActivity.this.finish();
        } else if (id == R.id.buttonM1Card) {//跳转到M1卡界面
            Intent intent = new Intent(this, M1CardActivity.class);
            startActivity(intent);
        }
    }

    private void cancelTask() {
        if (myTask != null) {
            myTask.cancel(true);
            myTask = null;
            buttonCycleReadCard.setEnabled(true);
            buttonStopCycle.setEnabled(false);
        }
    }


    private class MyTask extends AsyncTask<Integer, Integer, Void> {
        IDCardInfo idCardInfo = null;
        boolean ret = false;
        long startTime = 0;
        long time = 0;
        long endTime = 0;
        //int readCardTime = 0;
        List<Integer> myList = new ArrayList<>();//列表

        @Override
        protected Void doInBackground(Integer... param) {
            new Thread(new Runnable() { //在子线程中更新UI
                @Override
                public void run() {//线程报错
                    while (bOpen /*|| myTask != null || !myTask.isCancelled()*/) {//bOpen == true
                        //if (!bOpen) break;
                        /*if (myTask == null) {
                            break;
                        }
                        if (myTask.isCancelled()) {
                            break;
                        }*/
                        if (myTask == null || myTask.isCancelled()) {
                            break;
                        }
                        try {
                            publishProgress(0);//启动onProgressUpdate()
                            boolean isFindCard = Authenticate();
                            Log.d(TAG, "run isFindCard -->"+isFindCard);

                            startTime = System.currentTimeMillis();
                            //Authenticate();
                            if (!isFindCard){
                                idCardInfo = new IDCardInfo();
                                ret = idCardReader.readCard(0, 1, idCardInfo);
                                //publishProgress(0);//启动onProgressUpdate(),更新UI
                                //readCardTime++;
                            }
                            /*idCardInfo = new IDCardInfo();
                            ret = idCardReader.readCard(0, 1, idCardInfo);*/
                            //publishProgress(0);//启动onProgressUpdate()
                            else {
                                Log.d(TAG,"isFindCard's value -->"+isFindCard);
                            }
                            try {//线程休眠,频繁读卡操作保证线程不阻塞
                                Thread.sleep(100);
                            } catch (InterruptedException e) {
                                e.printStackTrace();
                            }
                            endTime = System.currentTimeMillis();
                            time = (endTime - startTime);
                            if (time > 1100){//超时处理
                                myList.remove(time);
                            } else {
                                myList.add((int) time);
                            }
                        } catch (IDCardReaderException e) {
                            e.printStackTrace();
                        } catch (Exception e){
                            e.printStackTrace();
                        }
                    }
                }
            }).start();
            return null;
        }

        @Override
        protected void onProgressUpdate(Integer... values) {
            super.onProgressUpdate(values);
            Log.d(TAG, "onProgressUpdate: ret --> "+ ret);
            if (ret) { //ret --> true
                tv_time.setText(time + "ms");
                countReadTime(myList);
                OnBnRead(idCardInfo, ret);
                /*for (Integer integer : myList) {
                    tv_timeCount.setText(integer + "次");
                }*/
            } else { //ret --> false
                tv_time.setText(0 + "ms");
                //myList.remove(myList.size());
            }
            FileUtils.saveToTxt(IdReaderActivity.this,"testLog.txt", myList);//耗时操作
        }
    }

    //add by ljh
    public void countReadTime(List list){
        for (int i = 1; i <= list.size(); i++) {
            tv_timeCount.setText(i + "次");
        }
    }
    //add end

    public void OnBnOpen() {
        /*try {
            // Define output log level
            LogHelper.setLevel(Log.VERBOSE);
            // Start fingerprint sensor
            Map idParams = new HashMap();
            idParams.put(ParameterHelper.PARAM_SERIAL_SERIALNAME, product.getIdSerialName());
            //add log by ljh
            Log.d(TAG, "OnBnOpen: product.getIdSerialName-->"+product.getIdSerialName());
            idParams.put(ParameterHelper.PARAM_SERIAL_BAUDRATE, idBaudRate);
            idCardReader = IDCardReaderFactory.createIDCardReader(this, TransportType.SERIALPORT, idParams);
            if (idCardReader != null) {
                idCardReader.open(0);
                //Thread.sleep(50);
                Thread.sleep(100);
                if (idCardReader.getStatus(0)) {
                    textViewStatus.setText(getString(R.string.idreader_state));//就绪
                    bOpen = true;//可以打开
                }
            }
        } catch (IDCardReaderException e) {
            LogHelper.d(getString(R.string.connect_fail) + ": " + e.getErrorCode() + "\n" + getString(R.string.error_info) + ": " + e.getMessage() + "\n" + getString(R.string.error_code) + e.getInternalErrorCode());
        } catch (InterruptedException e) {
            e.printStackTrace();
        }*/
        try {
            // 使用设备管理器打开设备
            if (deviceManager.openDevice()) {
                textViewStatus.setText(getString(R.string.idreader_state));
            } else {
                LogHelper.d(getString(R.string.connect_fail));
            }
        } catch (Exception e) {
            LogHelper.d(getString(R.string.connect_fail) + ": " + e.getMessage());
        }
    }

    // 放卡一直读取不判断该返回值继续读卡
    // The card is read all the time and the return value is not judged.
    public /*synchronized*/ boolean Authenticate() {//加了个锁:synchronized确保不会出现死锁问题
        /*try {
            idCardReader.findCard(0);//这里报错
            Log.d(TAG, "Authenticate:is findCard(0)? -->"+idCardReader.findCard(0));
            idCardReader.selectCard(0);
            Log.d(TAG, "Authenticate:is selectCard(0)? -->"+idCardReader.selectCard(0));
            return true;
        } catch (IDCardReaderException e) {
            e.printStackTrace();
            return false;
        }*/
        try {
            IDCardReader reader = deviceManager.getIDCardReader();
            if (reader != null) {
                reader.findCard(0);
                reader.selectCard(0);
                return true;
            }
        } catch (IDCardReaderException e) {
            e.printStackTrace();
        }
        return false;
    }

    public void OnBnRead(IDCardInfo idCardInfo, boolean ret) {
        if (ret) {
            textViewName.setText(getString(R.string.sdtname) + idCardInfo.getName());
            textViewSex.setText(getString(R.string.sdtsex) + idCardInfo.getSex());
            textViewNation.setText(getString(R.string.sdtnation) + idCardInfo.getNation());
            textViewBirthday.setText(getString(R.string.sdtbirthday) + idCardInfo.getBirth());
            textViewAddress.setText(getString(R.string.sdtaddress) + idCardInfo.getAddress());
            textViewPIDNo.setText(getString(R.string.sdtpidno) + idCardInfo.getId());
            textViewGrantDept.setText(getString(R.string.sdtgrantdept) + idCardInfo.getDepart());
            textViewUserLife.setText(getString(R.string.sdtuserlife) + idCardInfo.getValidityTime());

            IDCardReader reader = deviceManager.getIDCardReader();
            if (reader != null && idCardInfo.getPhotolength() > 0) {
                byte[] buf = new byte[WLTService.imgLength];
                if (1 == WLTService.wlt2Bmp(idCardInfo.getPhoto(), buf)) {
                    Bitmap bitmap = IDPhotoHelper.Bgr2Bitmap(buf);
                    imageViewPhoto.setImageBitmap(bitmap);
                    String path = FileUtils.saveImg(bitmap, this);
                    LogHelper.d("save_path: " + path);
                }
            }
            player.start();
        } else {
            textViewName.setText(getString(R.string.sdtname));
            textViewSex.setText(getString(R.string.sdtsex));
            textViewNation.setText(getString(R.string.sdtnation));
            textViewBirthday.setText(getString(R.string.sdtbirthday));
            textViewAddress.setText(getString(R.string.sdtaddress));
            textViewPIDNo.setText(getString(R.string.sdtpidno));
            textViewGrantDept.setText(getString(R.string.sdtgrantdept));
            textViewUserLife.setText(getString(R.string.sdtuserlife));
            imageViewPhoto.setImageResource(R.drawable.photo);
        }
    }


    public void OnBnClose() {
        try {
            idCardReader.close(0);
        } catch (IDCardReaderException e) {
            LogHelper.d(getString(R.string.close_fail) + ": " + e.getErrorCode() + "\n" + getString(R.string.error_info) + ": " + e.getMessage() + "\n" + getString(R.string.error_code) + e.getInternalErrorCode());
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu, menu);
        return true;
    }

    @Override
    public boolean onMenuItemClick(MenuItem menuItem) {
        if (menuItem.getItemId() == R.id.menu_btn_about) {
            Intent intent = new Intent(this, AboutActivity.class);
            startActivity(intent);
        }
        return false;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        OnBnClose();
        cancelTask();
//        IDCardReaderFactory.destroy(idCardReader);//工厂类IDCardReaderFactory
//        PowerUtil.power("0");
    }
}
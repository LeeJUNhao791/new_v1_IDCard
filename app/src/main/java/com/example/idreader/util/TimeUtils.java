package com.example.idreader.util;

import android.text.format.Time;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class TimeUtils {
    private  static long lastClickTime=0;//上次点击的时间
    private  static int spaceTime = 1300;//时间间隔

    public static boolean isFastClick() {
        long currentTime=System.currentTimeMillis ();//当前系统时间
        boolean isAllowClick;//是否允许点击
        if (currentTime - lastClickTime > spaceTime) {
            isAllowClick=false;
        } else {
            isAllowClick=true;
        }
        lastClickTime=currentTime;
        return isAllowClick;
    }


    public static String getNowTime() {
        String timeString=null;
        Time time=new Time ();
        time.setToNow ();
        String year=thanTen (time.year);
        String month=thanTen (time.month + 1);
        String monthDay=thanTen (time.monthDay);
        String hour=thanTen (time.hour);
        String minute=thanTen (time.minute);

        timeString=year + "-" + month + "-" + monthDay + " " + hour + ":"
                + minute;
        // System.out.println("-------timeString----------" + timeString);
        return timeString;
    }

    /**
     * 十一下加零
     *
     * @param str
     * @return
     */
    public static String thanTen(int str) {

        String string=null;

        if (str < 10) {
            string="0" + str;
        } else {

            string="" + str;

        }
        return string;
    }


    public static String getTimeDifference(String starTime, String endTime) {
        String timeString="";
        SimpleDateFormat dateFormat=new SimpleDateFormat ("yyyy-MM-dd HH:mm");

        try {
            Date parse=dateFormat.parse (starTime);
            Date parse1=dateFormat.parse (endTime);

            long diff=parse1.getTime () - parse.getTime ();

            long day=diff / (24 * 60 * 60 * 1000);
            long hour=(diff / (60 * 60 * 1000) - day * 24);
            long min=((diff / (60 * 1000)) - day * 24 * 60 - hour * 60);
            long s=(diff / 1000 - day * 24 * 60 * 60 - hour * 60 * 60 - min * 60);
            long ms=(diff - day * 24 * 60 * 60 * 1000 - hour * 60 * 60 * 1000
                    - min * 60 * 1000 - s * 1000);
            // System.out.println(day + "天" + hour + "小时" + min + "分" + s +
            // "秒");
            long hour1=diff / (60 * 60 * 1000);
            String hourString=hour1 + "";
            long min1=((diff / (60 * 1000)) - hour1 * 60);
            timeString=min1 + "分" + ms + "毫秒";
            // System.out.println(day + "天" + hour + "小时" + min + "分" + s +
            // "秒");

        } catch (ParseException e) {
            // TODO Auto-generated catch block
            e.printStackTrace ();
        }
        return timeString;

    }

    public static long getTimeMillis(String strTime) {
        long returnMillis=0;
        SimpleDateFormat sdf=new SimpleDateFormat ("yyyy/MM/dd HH:mm");
        Date d=null;
        try {
            d=sdf.parse (strTime);
            returnMillis=d.getTime ();
        } catch (ParseException e) {
            // Toast.makeText(MainActivity.this, e.toString(), Toast.LENGTH_SHORT).show();
        }
        return returnMillis;
    }


    public static String getDateToString(long time) {
        Date d=new Date (time);
        SimpleDateFormat mSimpleDateFormat=new SimpleDateFormat ("yyyy年MM月dd日HH时mm分ss秒SSS毫秒", Locale.getDefault ());
        return mSimpleDateFormat.format (d);
    }

    public static String getTimeExpend(long startTime, long endTime) {
        //传入字串类型 2016/06/28 08:30
        long longStart=startTime; //获取开始时间毫秒数
        long longEnd=endTime;  //获取结束时间毫秒数
        long longExpend=longEnd - longStart;  //获取时间差

        long longHours=longExpend / (60 * 60 * 1000); //根据时间差来计算小时数
        long longMinutes=(longExpend - longHours * (60 * 60 * 1000)) / (60 * 1000);   //根据时间差来计算分钟数
        long day=longExpend / (1000 * 60 * 60 * 24);   //以天数为单位取整
        //  long hour=(longExpend / (60 * 60 * 1000) - day * 24);    //以小时为单位取整
        //  long min=((longExpend / (60 * 1000)) - day * 24 * 60 - hour * 60); //以分钟为单位取整
        long second=(longExpend / 1000 - day * 24 * 60 * 60 - longHours * 60 * 60 - longMinutes * 60);//秒

        return second + "秒";
    }
}

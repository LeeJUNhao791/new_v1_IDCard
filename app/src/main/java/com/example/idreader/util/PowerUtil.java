package com.example.idreader.util;

import java.io.File;
import java.io.FileWriter;

public class PowerUtil {

    private static String S2 = "/proc/gpiocontrol/set_id";
//    private static String S2 = "/proc/gpiocontrol/set_uhf";
    private static String set_uart = "/proc/gpiocontrol/set_uart";

    public static void power(String id) {
        try {
            FileWriter localFileWriterOn = new FileWriter(new File(S2));
            localFileWriterOn.write(id);
            localFileWriterOn.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }


    public static void set_uart(String id) {
        try {
            FileWriter localFileWriterOn = new FileWriter(new File(set_uart));
            localFileWriterOn.write(id);
            localFileWriterOn.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }


}

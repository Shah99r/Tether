package com.example.tether;

import android.content.Context;
import android.telephony.SmsManager;

import java.util.ArrayList;

public class SmsSender {
    public static void send(Context c, String number, String text) {
        if (number == null || number.trim().isEmpty()) return;
        try {
            SmsManager sm;
            try { sm = c.getSystemService(SmsManager.class); }
            catch (Throwable t) { sm = SmsManager.getDefault(); }
            ArrayList<String> parts = sm.divideMessage(text);
            if (parts.size() <= 1) sm.sendTextMessage(number, null, text, null, null);
            else sm.sendMultipartTextMessage(number, null, parts, null, null);
        } catch (Throwable ignored) { }
    }
}

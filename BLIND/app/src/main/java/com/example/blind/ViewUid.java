package com.example.blind;

import androidx.annotation.RequiresApi;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.StrictMode;
import android.preference.PreferenceManager;
import android.provider.ContactsContract;
import android.provider.Settings;
import android.speech.tts.TextToSpeech;
import android.telephony.SmsManager;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.lang.reflect.Array;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class ViewUid extends ListeningActivity {
    TextView UIDField, showText;
    Button confirm;
    String UID;
    SharedPreferences sh;
    String ip = "192.168.43.152";
    TextToSpeech tts;
    String path;
    NidCap nc = null;
    String res, fileName;
    int f=0;
    @RequiresApi(api = Build.VERSION_CODES.M)
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_view_uid);

        UID = Settings.Secure.getString(getContentResolver(),
                Settings.Secure.ANDROID_ID);
        // Controls
        UIDField = findViewById(R.id.textView);
        confirm = findViewById(R.id.button);
        showText = findViewById(R.id.textView3);

        // Shared Preference
        sh = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
        SharedPreferences.Editor ed = sh.edit();
        ed.putString("UID", UID);
        ed.putString("ip", ip);
        ed.commit();
        // End


        // Listening Activity
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        // End

        Intent i = new Intent(getApplicationContext(), LocationService.class);
        UIDField.setText(UID);

        final Activity ac = this;
        if (sh.getString("reg", "").equals("true")) {
            getPhone(sh, ed);
            startService(i);
            context = getApplicationContext();
            try {
                VoiceRecognitionListener.getInstance().setListener(this);
            } catch (Exception e) {
                Toast.makeText(context, e.getMessage(), Toast.LENGTH_LONG).show();
            }
            startListening();

            tts = new TextToSpeech(ViewUid.this, new TextToSpeech.OnInitListener() {

                @Override
                public void onInit(int status) {
                    if (status != TextToSpeech.ERROR) {
                        tts.setLanguage(Locale.UK);
                    }
                }
            });
            nc = new NidCap(ac, tts);

            // Add the code that should run every time the app opens
            confirm.setText("Registered");
            confirm.setEnabled(false);
//            ConvertTextToSpeech("Welcome to angel eyes");
        }
        // Only required the first time the app in opened!
        else {
            confirm.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    getPhone(sh, ed);
                    startService(i);
                    tts = new TextToSpeech(ViewUid.this, new TextToSpeech.OnInitListener() {

                        @Override
                        public void onInit(int status) {
                            if (status != TextToSpeech.ERROR) {
                                tts.setLanguage(Locale.UK);
                            }
                        }
                    });
                    nc = new NidCap(ac, tts);

                    confirm.setText("Running");
                    confirm.setEnabled(false);
                    ed.putString("reg", "true");
                    ed.commit();
                }
            });
        }
        try {
            if (android.os.Build.VERSION.SDK_INT > 9) {
                StrictMode.ThreadPolicy policy = new StrictMode.ThreadPolicy.Builder().permitAll().build();
                StrictMode.setThreadPolicy(policy);
            }
        } catch (Exception e) {
        }
    }


    void getPhone(SharedPreferences sh, SharedPreferences.Editor ed) {

        // Get Phone Number START
        if (sh.getString("carephone", "").equals("")) {
            RequestQueue queue = Volley.newRequestQueue(ViewUid.this);
            final String url = "http://" + sh.getString("ip", "") + ":5000/getphone";
            StringRequest stringRequest = new StringRequest(Request.Method.POST, url, new Response.Listener<String>() {
                @Override
                public void onResponse(String response) {
                    try {
                        JSONObject json = new JSONObject(response);
                        String status = json.getString("status");

                        if (status.equalsIgnoreCase("error")) {

                        } else {
                            String contact = json.getString("contact");
                            String blindName = json.getString("bname");
                            ed.putString("carephone", contact);
                            ed.putString("name", blindName);
                            ed.commit();
                        }
                    } catch (JSONException e) {
                        e.printStackTrace();
                    }
                }

            }, new Response.ErrorListener() {
                @Override
                public void onErrorResponse(VolleyError error) {
                    Toast.makeText(getApplicationContext(), "Error" + error, Toast.LENGTH_LONG).show();
                }
            }) {
                @Override
                protected Map<String, String> getParams() {
                    Map<String, String> params = new HashMap<>();
                    params.put("imei", sh.getString("UID", ""));
                    return params;
                }
            };
            queue.add(stringRequest);
        }
        // Get Phone Number END

    }

    public static String text = "";

    @Override
    public void processVoiceCommands(String... voiceCommands) {
        text = voiceCommands[0];
        showText.setText(text);
        if (text.contains("read")) {
            String filepath = Environment.getExternalStorageDirectory() + "/abc.jpg";
            res = uploadFile(filepath);
            if (res.equals("error")) {
                Toast.makeText(getApplicationContext(), "OCR ERROR", Toast.LENGTH_LONG).show();
            } else {
                showText.setText(res);
                ConvertTextToSpeech(res);
            }
        }
        else if (text.contains("help")) {

            RequestQueue queue = Volley.newRequestQueue(ViewUid.this);
            final String url = "http://" + sh.getString("ip", "") + ":5000/getvolphone";
            StringRequest stringRequest = new StringRequest(Request.Method.GET, url, new Response.Listener<String>() {
                @Override
                public void onResponse(String response) {
                    try {
                        JSONObject json = new JSONObject(response);
                        String contactNumber = json.getString("volphone");
                        // Whatsapp VidCall START
                        Cursor cursor = context.getContentResolver ()
                                .query (
                                        ContactsContract.Data.CONTENT_URI,
                                        new String [] { ContactsContract.Data._ID },
                                        ContactsContract.RawContacts.ACCOUNT_TYPE + " = 'com.whatsapp' " +
                                                "AND " + ContactsContract.Data.MIMETYPE + " = 'vnd.android.cursor.item/vnd.com.whatsapp.video.call' " +
                                                "AND " + ContactsContract.CommonDataKinds.Phone.NUMBER + " LIKE '%" + contactNumber + "%'",
                                        null,
                                        ContactsContract.Contacts.DISPLAY_NAME
                                );

                        if (cursor == null) {
                            // throw an exception
                        }

                        long id = -1;
                        while (cursor.moveToNext()) {
                            id = cursor.getLong (cursor.getColumnIndex (ContactsContract.Data._ID));


                            Intent intent = new Intent ();
                            intent.setAction (Intent.ACTION_VIEW);

                            intent.setDataAndType (Uri.parse ("content://com.android.contacts/data/" + id), "vnd.android.cursor.item/vnd.com.whatsapp.voip.call");
                            intent.setPackage ("com.whatsapp");


                            startActivity (intent);
                        }

                        if (!cursor.isClosed ()) {
                            cursor.close ();
                        }

                        // Whatsapp Code END

                    } catch (JSONException e) {
                        e.printStackTrace();
                    }
                }

            }, new Response.ErrorListener() {
                @Override
                public void onErrorResponse(VolleyError error) {
                    Toast.makeText(getApplicationContext(), "Error" + error, Toast.LENGTH_LONG).show();
                }
            }) {
                @Override
                protected Map<String, String> getParams() {
                    Map<String, String> params = new HashMap<>();
                    return params;
                }
            };
            queue.add(stringRequest);
        }
        else if (text.contains("go to")) {
            String[] Words = text.split(" ", 0);
            String dest = "";
            for (int i =2; i < Words.length; i++) {
                dest += Words[i];
                dest += '+';
            }
            Intent intent = new Intent(android.content.Intent.ACTION_VIEW,
                    Uri.parse("https://www.google.com/maps/dir/?api=1&destination=" + dest));
            startActivity(intent);
        }
        restartListeningService();
    }

    public String uploadFile(String sourceFileUri) {
        try {
            String fileName;
            fileName = sourceFileUri;
            String upLoadServerUri = "http://" + sh.getString("ip", "") + ":5000/ocr";
//            Toast.makeText(getApplicationContext(),"url----"+upLoadServerUri,Toast.LENGTH_LONG).show();

            FileUpload fp = new FileUpload(fileName);
            Map mp = new HashMap<String, String>();

            String res = fp.multipartRequest(upLoadServerUri, mp, fileName, "files", "application/octet-stream");
            return res;

        } catch (Exception e) {
//            Toast.makeText(getApplicationContext(),"error"+e,Toast.LENGTH_LONG).show();
            return "err";
        }
    }

    private void ConvertTextToSpeech(String text) {
        // TODO Auto-generated method stub
        if (text == null || "".equals(text)) {
            text = "Content not available";
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null);
        } else
            tts.speak(text + "", TextToSpeech.QUEUE_FLUSH, null);
//############################################################################################################

        String contactNumber = "Your Contact Number"; // to change with real value
        Cursor cursor = context.getContentResolver()
                .query(
                        ContactsContract.Data.CONTENT_URI,
                        new String[]{ContactsContract.Data._ID},
                        ContactsContract.RawContacts.ACCOUNT_TYPE + " = 'com.whatsapp' " +
                                "AND " + ContactsContract.Data.MIMETYPE + " = 'vnd.android.cursor.item/vnd.com.whatsapp.video.call' " +
                                "AND " + ContactsContract.CommonDataKinds.Phone.NUMBER + " LIKE '%" + contactNumber + "%'",
                        null,
                        ContactsContract.Contacts.DISPLAY_NAME
                );

        if (cursor == null) {
            // throw an exception
        }

        long id = -1;
        while (cursor.moveToNext()) {
            id = cursor.getLong(cursor.getColumnIndex(ContactsContract.Data._ID));


            Intent intent = new Intent();
            intent.setAction(Intent.ACTION_VIEW);

            intent.setDataAndType(Uri.parse("content://com.android.contacts/data/" + id), "vnd.android.cursor.item/vnd.com.whatsapp.voip.call");
            intent.setPackage("com.whatsapp");

            startActivity(intent);
        }

        if (!cursor.isClosed()) {
            cursor.close();
        }

    }
}

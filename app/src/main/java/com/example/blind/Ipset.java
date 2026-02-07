package com.example.blind;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;

public class Ipset extends AppCompatActivity {
    EditText e1;
    Button b1;
    String ipaddress;
    SharedPreferences sh;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ipset);
        e1=(EditText)findViewById(R.id.editTextTextPersonName50);
        sh= PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
        b1=(Button) findViewById(R.id.button50);

        e1.setText(sh.getString("ip","192.168.43.85"));
        b1.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                ipaddress=e1.getText().toString();
                SharedPreferences.Editor ed=sh.edit();
                ed.putString("ip",ipaddress);
                ed.commit();
                startActivity(new Intent(getApplicationContext(),ViewUid.class));
            }
        });
    }
}
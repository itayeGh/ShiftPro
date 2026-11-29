package com.example.shiftpro;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;
import java.util.Map;

public class WageRatesActivity extends AppCompatActivity {

    private EditText etEmployeeName;
    private EditText etHourlyRate;
    private EditText etOvertimeMultiplier;
    private EditText etTravelRate;
    private Button btnSaveSettings;
    private Button btnHome;
    private DatabaseReference userRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_wage_rates);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("תעריפי שכר והגדרות");
        }

        userRef = FirebaseDatabase.getInstance().getReference("users").child("profile");

        etEmployeeName = (EditText) findViewById(R.id.etEmployeeName);
        etHourlyRate = (EditText) findViewById(R.id.etHourlyRate);
        etOvertimeMultiplier = (EditText) findViewById(R.id.etOvertimeMultiplier);
        etTravelRate = (EditText) findViewById(R.id.etTravelRate);
        btnSaveSettings = (Button) findViewById(R.id.btnSaveSettings);
        btnHome = (Button) findViewById(R.id.btnHome);

        loadCurrentSettings();

        btnSaveSettings.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveSettings();
            }
        });

        btnHome.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(WageRatesActivity.this, MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent);
            }
        });
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            Intent intent = new Intent(WageRatesActivity.this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void loadCurrentSettings() {
        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    String name = snapshot.child("name").getValue(String.class);
                    Double hourly = snapshot.child("hourlyRate").getValue(Double.class);
                    Double overtime = snapshot.child("overtimeMultiplier").getValue(Double.class);
                    Double travel = snapshot.child("travelRate").getValue(Double.class);

                    if (name != null) etEmployeeName.setText(name);
                    if (hourly != null) etHourlyRate.setText(String.valueOf(hourly));
                    if (overtime != null) etOvertimeMultiplier.setText(String.valueOf(overtime));
                    if (travel != null) etTravelRate.setText(String.valueOf(travel));
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                // Ignore
            }
        });
    }

    private void saveSettings() {
        String name = etEmployeeName.getText().toString().trim();
        String hourlyStr = etHourlyRate.getText().toString().trim();
        String overtimeStr = etOvertimeMultiplier.getText().toString().trim();
        String travelStr = etTravelRate.getText().toString().trim();

        if (name.equals("") || hourlyStr.equals("") || overtimeStr.equals("") || travelStr.equals("")) {
            Toast.makeText(WageRatesActivity.this, "נא למלא את כל השדות", Toast.LENGTH_SHORT).show();
            return;
        }

        double hourlyRate = Double.parseDouble(hourlyStr);
        double overtimeRate = Double.parseDouble(overtimeStr);
        double travelRate = Double.parseDouble(travelStr);

        Map<String, Object> userData = new HashMap<>();
        userData.put("name", name);
        userData.put("hourlyRate", hourlyRate);
        userData.put("overtimeMultiplier", overtimeRate);
        userData.put("travelRate", travelRate);

        userRef.setValue(userData).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                Toast.makeText(WageRatesActivity.this, "ההגדרות נשמרו בפיירבייס בהצלחה!", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(WageRatesActivity.this, "שגיאה בשמירת ההגדרות", Toast.LENGTH_SHORT).show();
            }
        });
    }
}

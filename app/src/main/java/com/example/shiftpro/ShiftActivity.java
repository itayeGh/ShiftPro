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

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

// מחלקת ניהול משמרת (תיעוד תחילת וסיום משמרת)
public class ShiftActivity extends AppCompatActivity {

    // שדות הקלט בטופס עבור תאריך, שעות, הפסקות ונסיעות
    private EditText etShiftDate;
    private EditText etStartTime;
    private EditText etEndTime;
    private EditText etBreakMinutes;
    private EditText etTravelAmount;
    private Button btnSaveShift;
    private Button btnHome;

    // הפניות לטבלאות ב-Firebase
    private DatabaseReference shiftsRef;
    private DatabaseReference userRef;

    // תעריפי ברירת מחדל לשכר ושעות נוספות
    private double defaultHourlyRate = 50.0;
    private double defaultOvertimeMultiplier = 1.25;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shift); // טעינת קובץ העיצוב



        // אתחול החיבור ל-Firebase
        shiftsRef = FirebaseDatabase.getInstance().getReference("shifts");
        userRef = FirebaseDatabase.getInstance().getReference("users").child("profile");

        // קישור שדות הקלט מה-XML למשתנים
        etShiftDate = (EditText) findViewById(R.id.etShiftDate);
        etStartTime = (EditText) findViewById(R.id.etStartTime);
        etEndTime = (EditText) findViewById(R.id.etEndTime);
        etBreakMinutes = (EditText) findViewById(R.id.etBreakMinutes);
        etTravelAmount = (EditText) findViewById(R.id.etTravelAmount);
        btnSaveShift = (Button) findViewById(R.id.btnSaveShift);
        btnHome = (Button) findViewById(R.id.btnHome);

        // מילוי אוטומטי של התאריך הנוכחי בטופס
        String currentDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        etShiftDate.setText(currentDate);

        // שליפת תעריפי השכר המעודכנים של העובד מ-Firebase
        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    Double hourly = snapshot.child("hourlyRate").getValue(Double.class);
                    Double overtime = snapshot.child("overtimeMultiplier").getValue(Double.class);
                    if (hourly != null) defaultHourlyRate = hourly;
                    if (overtime != null) defaultOvertimeMultiplier = overtime;
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                // טיפול בשגיאה
            }
        });

        // מאזין ללחיצה על כפתור שמירת המשמרת
        btnSaveShift.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveShiftToFirebase();
            }
        });

        // מאזין ללחיצה על כפתור החזור למסך הבית התחתון
        btnHome.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(ShiftActivity.this, MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent);
            }
        });
    }

    // טיפול בלחיצה על כפתור החזור בסרגל העליון
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            Intent intent = new Intent(ShiftActivity.this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    // פונקציה המחשבת שעות, שעות נוספות, שכר כולל ושומרת את המשמרת ב-Firebase
    private void saveShiftToFirebase() {
        String date = etShiftDate.getText().toString().trim();
        String startTime = etStartTime.getText().toString().trim();
        String endTime = etEndTime.getText().toString().trim();
        String breakStr = etBreakMinutes.getText().toString().trim();
        String travelStr = etTravelAmount.getText().toString().trim();

        // בדיקה ששדות החובה מלאים
        if (date.equals("") || startTime.equals("") || endTime.equals("")) {
            Toast.makeText(ShiftActivity.this, "נא למלא תאריך, שעת התחלה ושעת סיום", Toast.LENGTH_SHORT).show();
            return;
        }

        int breakMinutes = breakStr.equals("") ? 0 : Integer.parseInt(breakStr);
        double travelAmount = travelStr.equals("") ? 0.0 : Double.parseDouble(travelStr);

        // חישוב שעות עבודה, שעות נוספות (מעל 8 שעות) ושכר סופי
        double totalHours = calculateHours(startTime, endTime, breakMinutes);
        double regularHours = Math.min(totalHours, 8.0);
        double overtimeHours = totalHours > 8.0 ? totalHours - 8.0 : 0.0;
        double totalPay = (regularHours * defaultHourlyRate) + (overtimeHours * defaultHourlyRate * defaultOvertimeMultiplier) + travelAmount;

        // יצירת מזהה ייחודי למשמרת ב-Firebase
        String shiftId = shiftsRef.push().getKey();
        if (shiftId == null) {
            shiftId = String.valueOf(System.currentTimeMillis());
        }

        // יצירת אובייקט משמרת ושמירתו במסד הנתונים
        ShiftModel shift = new ShiftModel(
                shiftId, date, startTime, endTime, breakMinutes, travelAmount,
                defaultHourlyRate, defaultOvertimeMultiplier, totalHours, overtimeHours, totalPay
        );

        shiftsRef.child(shiftId).setValue(shift).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                Toast.makeText(ShiftActivity.this, "המשמרת נשמרה בהצלחה בפיירבייס!", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(ShiftActivity.this, "שגיאה בשמירת המשמרת", Toast.LENGTH_SHORT).show();
            }
        });
    }

    // פונקציית עזר לחישוב מספר שעות העבודה מתוך שעת התחלה, שעת סיום והפסקות
    private double calculateHours(String start, String end, int breakMinutes) {
        try {
            String[] startParts = start.split(":");
            String[] endParts = end.split(":");
            int startMinutes = Integer.parseInt(startParts[0]) * 60 + Integer.parseInt(startParts[1]);
            int endMinutes = Integer.parseInt(endParts[0]) * 60 + Integer.parseInt(endParts[1]);

            int diffMinutes = endMinutes - startMinutes;
            if (diffMinutes < 0) {
                diffMinutes += 24 * 60; // במקרה שהמשמרת חצתה את חצות
            }
            diffMinutes -= breakMinutes;
            if (diffMinutes < 0) {
                diffMinutes = 0;
            }

            return (double) diffMinutes / 60.0;
        } catch (Exception e) {
            return 0.0;
        }
    }
}

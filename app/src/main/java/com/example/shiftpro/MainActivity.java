package com.example.shiftpro;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.android.material.button.MaterialButton;

// מחלקת המסך הראשי (לוח הבקרה) של האפליקציה
public class MainActivity extends AppCompatActivity {

    // הגדרת משתני תצוגה להצגת סיכום שכר ושעות במסך הבית
    private TextView tvHomeTotalPay;
    private TextView tvHomeTotalHours;

    // הגדרת חיבורים לבסיס הנתונים של פיירבייס עבור משמרות וימי מחלה
    private DatabaseReference shiftsRef;
    private DatabaseReference sickRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main); // טעינת קובץ עיצוב ה-XML של מסך הבית

        // אתחול ההפניות לטבלאות ב-Firebase Realtime Database
        shiftsRef = FirebaseDatabase.getInstance().getReference("shifts");
        sickRef = FirebaseDatabase.getInstance().getReference("sick_days");

        // קישור רכיבי הטקסט מה-XML למשתנים בקוד
        tvHomeTotalPay = (TextView) findViewById(R.id.tvHomeTotalPay);
        tvHomeTotalHours = (TextView) findViewById(R.id.tvHomeTotalHours);

        // קישור כפתורי הניווט והקבוצה מה-XML למשתנים בקוד
        MaterialButton btnOpenShift = (MaterialButton) findViewById(R.id.btnOpenShift);
        MaterialButton btnOpenHistory = (MaterialButton) findViewById(R.id.btnOpenHistory);
        MaterialButton btnOpenSummary = (MaterialButton) findViewById(R.id.btnOpenSummary);
        MaterialButton btnOpenWageRates = (MaterialButton) findViewById(R.id.btnOpenWageRates);
        MaterialButton btnOpenSickDays = (MaterialButton) findViewById(R.id.btnOpenSickDays);
        MaterialButton btnOpenSchedule = (MaterialButton) findViewById(R.id.btnOpenSchedule);
        MaterialButton btnSwitchGroupHome = (MaterialButton) findViewById(R.id.btnSwitchGroupHome);
        MaterialButton btnLogOut = (MaterialButton) findViewById(R.id.btnLogOut);

        // הגדרת מאזין ללחיצה על כפתור תיעוד משמרת חדשה - פתיחת ShiftActivity
        btnOpenShift.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, ShiftActivity.class);
                startActivity(intent);
            }
        });

        // הגדרת מאזין ללחיצה על כפתור היסטוריית משמרות - פתיחת ShiftHistoryActivity
        btnOpenHistory.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, ShiftHistoryActivity.class);
                startActivity(intent);
            }
        });

        // הגדרת מאזין ללחיצה על כפתור סיכום חודשי - פתיחת MonthlySummaryActivity
        btnOpenSummary.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, MonthlySummaryActivity.class);
                startActivity(intent);
            }
        });

        // הגדרת מאזין ללחיצה על כפתור תעריפי שכר והגדרות - פתיחת WageRatesActivity
        btnOpenWageRates.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, WageRatesActivity.class);
                startActivity(intent);
            }
        });

        // הגדרת מאזין ללחיצה על כפתור ניהול ימי מחלה - פתיחת SickDaysActivity
        btnOpenSickDays.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, SickDaysActivity.class);
                startActivity(intent);
            }
        });

        // הגדרת מאזין ללחיצה על כפתור סידור עבודה וטבלת משמרות - פתיחת WeeklyScheduleActivity
        btnOpenSchedule.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, WeeklyScheduleActivity.class);
                startActivity(intent);
            }
        });

        // הגדרת מאזין ללחיצה על כפתור החלפת קבוצת עבודה - מעבר לדיאלוג בחירת קבוצה ב-WeeklyScheduleActivity
        btnSwitchGroupHome.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, WeeklyScheduleActivity.class);
                intent.putExtra("CHANGE_GROUP", true);
                startActivity(intent);
            }
        });

        // הגדרת מאזין ללחיצה על כפתור התנתקות (Logout) - ניתוק מ-Firebase Auth ומחיקת הקבוצה השמורה
        btnLogOut.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                FirebaseAuth.getInstance().signOut();
                getSharedPreferences("ShiftProPrefs", MODE_PRIVATE).edit().remove("current_work_group").apply();

                Intent intent = new Intent(MainActivity.this, LoginActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            }
        });

        // קריאה לפונקציה המאזינה לנתונים מ-Firebase ומעדכנת את הסטטיסטיקה במסך הבית
        listenToFirebaseStats();
    }

    // פונקציה המאזינה בזמן אמת לנתוני המשמרות וימי המחלה ב-Firebase ומחשבת את הסיכום המצטבר
    private void listenToFirebaseStats() {
        shiftsRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot shiftSnapshot) {
                double totalPayFromShifts = 0.0;
                double totalHours = 0.0;

                // מעבר על כל המשמרות שנסמרו וחישוב סך השכר ושעות העבודה
                for (DataSnapshot ds : shiftSnapshot.getChildren()) {
                    ShiftModel shift = ds.getValue(ShiftModel.class);
                    if (shift != null) {
                        totalPayFromShifts += shift.getTotalPay();
                        totalHours += shift.getTotalHours();
                    }
                }

                final double finalShiftsPay = totalPayFromShifts;
                final double finalHours = totalHours;

                // קריאת נתוני ימי המחלה כדי להוסיף את התגמול שלהם לסך הכל
                sickRef.addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot sickSnapshot) {
                        double totalSickPay = 0.0;
                        for (DataSnapshot ds : sickSnapshot.getChildren()) {
                            SickDayModel sick = ds.getValue(SickDayModel.class);
                            if (sick != null) {
                                totalSickPay += sick.getCompensation();
                            }
                        }

                        // חישוב שכר כולל (משמרות + ימי מחלה) והצגתו על המסך
                        double totalPay = finalShiftsPay + totalSickPay;
                        tvHomeTotalPay.setText(String.format("₪%.2f", totalPay));
                        tvHomeTotalHours.setText("סהכ שעות: " + finalHours);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        // טיפול בשגיאה במידת הצורך
                    }
                });
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                // טיפול בשגיאה במידת הצורך
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateCurrentGroupDisplay();
    }

    // עדכון קבוצת העבודה המוצגת במסך הבית מתוך SharedPreferences
    private void updateCurrentGroupDisplay() {
        TextView tvHomeCurrentGroup = (TextView) findViewById(R.id.tvHomeCurrentGroup);
        if (tvHomeCurrentGroup != null) {
            String currentGroup = getSharedPreferences("ShiftProPrefs", MODE_PRIVATE).getString("current_work_group", "");
            if (currentGroup.equals("")) {
                tvHomeCurrentGroup.setText("קבוצת עבודה: לא נבחרה");
            } else {
                tvHomeCurrentGroup.setText("קבוצת עבודה: " + currentGroup);
            }
        }
    }
}

package com.example.shiftpro;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class MonthlySummaryActivity extends AppCompatActivity {

    private TextView tvTotalMonthlyPay;
    private TextView tvTotalMonthlyHours;
    private TextView tvSummaryDetails;
    private Button btnHome;
    private DatabaseReference shiftsRef;
    private DatabaseReference sickRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_monthly_summary);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("סיכום חודשי");
        }

        shiftsRef = FirebaseDatabase.getInstance().getReference("shifts");
        sickRef = FirebaseDatabase.getInstance().getReference("sick_days");

        tvTotalMonthlyPay = (TextView) findViewById(R.id.tvTotalMonthlyPay);
        tvTotalMonthlyHours = (TextView) findViewById(R.id.tvTotalMonthlyHours);
        tvSummaryDetails = (TextView) findViewById(R.id.tvSummaryDetails);
        btnHome = (Button) findViewById(R.id.btnHome);

        btnHome.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MonthlySummaryActivity.this, MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent);
            }
        });

        calculateMonthlySummary();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            Intent intent = new Intent(MonthlySummaryActivity.this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void calculateMonthlySummary() {
        shiftsRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot shiftSnapshot) {
                double totalPayFromShifts = 0.0;
                double totalHours = 0.0;

                for (DataSnapshot ds : shiftSnapshot.getChildren()) {
                    ShiftModel shift = ds.getValue(ShiftModel.class);
                    if (shift != null) {
                        totalPayFromShifts += shift.getTotalPay();
                        totalHours += shift.getTotalHours();
                    }
                }

                final double finalShiftsPay = totalPayFromShifts;
                final double finalHours = totalHours;

                sickRef.addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot sickSnapshot) {
                        double totalSickPay = 0.0;
                        int sickCount = (int) sickSnapshot.getChildrenCount();

                        for (DataSnapshot ds : sickSnapshot.getChildren()) {
                            SickDayModel sick = ds.getValue(SickDayModel.class);
                            if (sick != null) {
                                totalSickPay += sick.getCompensation();
                            }
                        }

                        double totalMonthlyPay = finalShiftsPay + totalSickPay;

                        tvTotalMonthlyPay.setText(String.format("₪%.2f", totalMonthlyPay));
                        tvTotalMonthlyHours.setText(finalHours + " שעות");
                        tvSummaryDetails.setText("סהכ ימי מחלה מנוהלים: " + sickCount + "\nהנתונים מסונכרנים בזמן אמת מול Firebase.");
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        // Ignore
                    }
                });
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(MonthlySummaryActivity.this, "שגיאה בחישוב הנתונים", Toast.LENGTH_SHORT).show();
            }
        });
    }
}

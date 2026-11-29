package com.example.shiftpro;

import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ShiftHistoryActivity extends AppCompatActivity {

    private DatabaseReference shiftsRef;
    private List<ShiftModel> shiftList;
    private ShiftAdapter adapter;
    private Button btnHome;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shift_history);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("היסטוריית משמרות");
        }

        shiftsRef = FirebaseDatabase.getInstance().getReference("shifts");
        ListView lvShifts = (ListView) findViewById(R.id.lvShifts);
        btnHome = (Button) findViewById(R.id.btnHome);
        shiftList = new ArrayList<>();

        adapter = new ShiftAdapter();
        lvShifts.setAdapter(adapter);

        btnHome.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(ShiftHistoryActivity.this, MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent);
            }
        });

        loadShiftsFromFirebase();

        lvShifts.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                final ShiftModel selectedShift = shiftList.get(position);
                new AlertDialog.Builder(ShiftHistoryActivity.this)
                        .setTitle("מחיקת משמרת")
                        .setMessage("האם ברצונך למחוק משמרת זו?")
                        .setPositiveButton("כן", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                if (selectedShift.getId() != null) {
                                    shiftsRef.child(selectedShift.getId()).removeValue().addOnCompleteListener(task -> {
                                        if (task.isSuccessful()) {
                                            Toast.makeText(ShiftHistoryActivity.this, "המשמרת נמחקה", Toast.LENGTH_SHORT).show();
                                        } else {
                                            Toast.makeText(ShiftHistoryActivity.this, "שגיאה במחיקת המשמרת", Toast.LENGTH_SHORT).show();
                                        }
                                    });
                                }
                            }
                        })
                        .setNegativeButton("לא", null)
                        .show();
            }
        });
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            Intent intent = new Intent(ShiftHistoryActivity.this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void loadShiftsFromFirebase() {
        shiftsRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                shiftList.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    ShiftModel shift = ds.getValue(ShiftModel.class);
                    if (shift != null) {
                        shiftList.add(shift);
                    }
                }
                Collections.reverse(shiftList);
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(ShiftHistoryActivity.this, "שגיאה בטעינת הנתונים", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private class ShiftAdapter extends ArrayAdapter<ShiftModel> {
        public ShiftAdapter() {
            super(ShiftHistoryActivity.this, R.layout.item_shift, shiftList);
        }

        @NonNull
        @Override
        public View getView(int position, View convertView, @NonNull ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(getContext()).inflate(R.layout.item_shift, parent, false);
            }

            ShiftModel shift = getItem(position);

            TextView tvDate = (TextView) convertView.findViewById(R.id.tvShiftDate);
            TextView tvPay = (TextView) convertView.findViewById(R.id.tvShiftPay);
            TextView tvTimes = (TextView) convertView.findViewById(R.id.tvShiftTimes);
            TextView tvDetails = (TextView) convertView.findViewById(R.id.tvShiftDetails);

            if (shift != null) {
                tvDate.setText(shift.getDate());
                tvPay.setText(String.format("₪%.2f", shift.getTotalPay()));
                tvTimes.setText(shift.getStartTime() + " - " + shift.getEndTime() + " (הפסקה: " + shift.getBreakMinutes() + " דק')");
                tvDetails.setText("סהכ שעות: " + shift.getTotalHours() + " | נוספות: " + shift.getOvertimeHours() + " | נסיעות: ₪" + shift.getTravelAmount());
            }

            return convertView;
        }
    }
}

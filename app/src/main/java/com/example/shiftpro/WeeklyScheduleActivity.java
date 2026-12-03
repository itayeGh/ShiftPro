package com.example.shiftpro;

import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// מחלקת סידור עבודה וטבלת משמרות שבועית עם קבוצות עבודה והרשאות מנהל
public class WeeklyScheduleActivity extends AppCompatActivity {

    private EditText etEmployeeNameReq;
    private Spinner spinnerDays;
    private Spinner spinnerShifts;
    private Button btnSubmitRequest;
    private Button btnHome;
    private ListView lvScheduleRequests;
    private TableLayout tableWeeklySchedule;

    private TextView tvCurrentGroup;
    private Button btnSwitchGroup;
    private Button btnLogOut;

    private DatabaseReference rootRef;
    private DatabaseReference scheduleRef;
    private DatabaseReference groupsRef;
    private ValueEventListener scheduleListener;

    private List<ScheduleRequestModel> requestList;
    private ScheduleAdapter adapter;
    private Map<String, String> assignedShiftsMap;

    private final String[] daysOfWeek = {"יום ראשון", "יום שני", "יום שלישי", "יום רביעי", "יום חמישי", "יום שישי"};
    private final String[] shiftTypes = {"בוקר", "ערב"};

    private String currentGroup = "";
    private static final String PREF_NAME = "ShiftProPrefs";
    private static final String KEY_GROUP = "current_work_group";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_weekly_schedule);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("סידור עבודה וטבלת משמרות");
        }

        rootRef = FirebaseDatabase.getInstance().getReference();
        groupsRef = rootRef.child("work_groups");

        etEmployeeNameReq = (EditText) findViewById(R.id.etEmployeeNameReq);
        spinnerDays = (Spinner) findViewById(R.id.spinnerDays);
        spinnerShifts = (Spinner) findViewById(R.id.spinnerShifts);
        btnSubmitRequest = (Button) findViewById(R.id.btnSubmitRequest);
        btnHome = (Button) findViewById(R.id.btnHome);
        lvScheduleRequests = (ListView) findViewById(R.id.lvScheduleRequests);
        tableWeeklySchedule = (TableLayout) findViewById(R.id.tableWeeklySchedule);

        tvCurrentGroup = (TextView) findViewById(R.id.tvCurrentGroup);
        btnSwitchGroup = (Button) findViewById(R.id.btnSwitchGroup);
        btnLogOut = (Button) findViewById(R.id.btnLogOut);

        ArrayAdapter<String> daysAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, daysOfWeek);
        daysAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerDays.setAdapter(daysAdapter);

        ArrayAdapter<String> shiftsAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, shiftTypes);
        shiftsAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerShifts.setAdapter(shiftsAdapter);

        requestList = new ArrayList<>();
        assignedShiftsMap = new HashMap<>();

        adapter = new ScheduleAdapter();
        lvScheduleRequests.setAdapter(adapter);

        btnSubmitRequest.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                submitShiftRequest();
            }
        });

        btnHome.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(WeeklyScheduleActivity.this, MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent);
            }
        });

        // מאזין ללחיצה על כפתור החלפת קבוצת עבודה
        btnSwitchGroup.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showGroupSelectionDialog();
            }
        });

        // מאזין ללחיצה על כפתור התנתקות מהמערכת
        btnLogOut.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                logoutUser();
            }
        });

        // בדיקה האם העובד כבר בחר קבוצת עבודה. אם לא - נציג דיאלוג כניסה / יצירת קבוצה
        SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        boolean changeGroup = getIntent().getBooleanExtra("CHANGE_GROUP", false);

        if (changeGroup) {
            showGroupSelectionDialog();
        } else {
            currentGroup = prefs.getString(KEY_GROUP, "");
            if (currentGroup.equals("")) {
                showGroupSelectionDialog();
            } else {
                updateCurrentGroupUI(currentGroup);
                initGroupSchedule(currentGroup);
            }
        }

        // ניהול בקשות משמרת (אישור מנהל או מחיקה)
        lvScheduleRequests.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                final ScheduleRequestModel req = requestList.get(position);

                checkIfAdmin(new AdminCheckCallback() {
                    @Override
                    public void onResult(final boolean isAdmin) {
                        CharSequence[] options;
                        if (isAdmin) {
                            options = new CharSequence[]{"אשר משמרת כמנהל (שבץ בטבלה)", "מחק בקשה"};
                        } else {
                            options = new CharSequence[]{"מחק בקשה (עובד)"};
                        }

                        new AlertDialog.Builder(WeeklyScheduleActivity.this)
                                .setTitle("ניהול בקשת משמרת")
                                .setItems(options, new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface dialog, int which) {
                                        if (isAdmin && which == 0) {
                                            // אישור משמרת כמנהל
                                            req.setStatus("מאושר על ידי מנהל");
                                            scheduleRef.child(req.getId()).setValue(req).addOnCompleteListener(task -> {
                                                if (task.isSuccessful()) {
                                                    Toast.makeText(WeeklyScheduleActivity.this, "המשמרת אושרה ושובצה בטבלה!", Toast.LENGTH_SHORT).show();
                                                }
                                            });
                                        } else {
                                            // מחיקת בקשה
                                            scheduleRef.child(req.getId()).removeValue().addOnCompleteListener(task -> {
                                                if (task.isSuccessful()) {
                                                    Toast.makeText(WeeklyScheduleActivity.this, "הבקשה נמחקה", Toast.LENGTH_SHORT).show();
                                                }
                                            });
                                        }
                                    }
                                })
                                .show();
                    }
                });
            }
        });
    }

    private interface AdminCheckCallback {
        void onResult(boolean isAdmin);
    }

    // פונקציית עזר לבדיקה האם המשתמש המחובר הוא מנהל הקבוצה הנוכחית
    private void checkIfAdmin(final AdminCheckCallback callback) {
        final FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null || currentGroup == null || currentGroup.isEmpty()) {
            callback.onResult(false);
            return;
        }

        if ("itayerez497@gmail.com".equalsIgnoreCase(user.getEmail())) {
            callback.onResult(true);
            return;
        }

        groupsRef.child(currentGroup).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                String adminUid = snapshot.child("adminUid").getValue(String.class);
                String adminEmail = snapshot.child("adminEmail").getValue(String.class);

                boolean isAdmin = (adminUid != null && adminUid.equals(user.getUid()))
                        || (adminEmail != null && user.getEmail() != null && adminEmail.equalsIgnoreCase(user.getEmail()));

                callback.onResult(isAdmin);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onResult(false);
            }
        });
    }

    // דיאלוג בחירה בין כניסה לקבוצת עבודה קיימת לבין יצירת קבוצה חדשה
    private void showGroupSelectionDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("בחר קבוצת עבודה");
        builder.setMessage("עליך להצטרף לקבוצת עבודה או ליצור קבוצה חדשה כדי לצפות בטבלת המשמרות.");

        builder.setPositiveButton("צור קבוצה חדשה", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                showCreateOrJoinGroupDialog(true);
            }
        });

        builder.setNegativeButton("הצטרף לקבוצה קיימת", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                showCreateOrJoinGroupDialog(false);
            }
        });

        builder.setCancelable(false);
        builder.show();
    }

    // דיאלוג להזנת שם קבוצה וסיסמה (ליצירה או הצטרפות)
    private void showCreateOrJoinGroupDialog(final boolean isCreation) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(isCreation ? "יצירת קבוצת עבודה חדשה" : "הצטרפות לקבוצת עבודה");

        View view = LayoutInflater.from(this).inflate(R.layout.dialog_group_auth, null);
        final EditText etGroupName = (EditText) view.findViewById(R.id.etGroupName);
        final EditText etGroupPassword = (EditText) view.findViewById(R.id.etGroupPassword);
        builder.setView(view);

        builder.setPositiveButton(isCreation ? "צור" : "היכנס", null);
        builder.setNegativeButton("ביטול", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                if (currentGroup == null || currentGroup.equals("")) {
                    finish();
                }
            }
        });

        final AlertDialog dialog = builder.create();
        dialog.setOnShowListener(new DialogInterface.OnShowListener() {
            @Override
            public void onShow(DialogInterface dialogInterface) {
                Button button = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
                button.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        String groupName = etGroupName.getText().toString().trim();
                        String password = etGroupPassword.getText().toString().trim();

                        if (groupName.equals("") || password.equals("")) {
                            Toast.makeText(WeeklyScheduleActivity.this, "נא למלא את שם הקבוצה והסיסמה", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        if (isCreation) {
                            // בדיקה ושמירת קבוצה חדשה ב-Firebase - המשתמש שיוצר את הקבוצה הופך למנהל שלה אוטומטית
                            groupsRef.child(groupName).addListenerForSingleValueEvent(new ValueEventListener() {
                                @Override
                                public void onDataChange(@NonNull DataSnapshot snapshot) {
                                    if (snapshot.exists()) {
                                        Toast.makeText(WeeklyScheduleActivity.this, "הקבוצה כבר קיימת. בחר שם אחר או הצטרף אליה.", Toast.LENGTH_LONG).show();
                                    } else {
                                        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
                                        groupsRef.child(groupName).child("password").setValue(password);
                                        if (user != null) {
                                            groupsRef.child(groupName).child("adminUid").setValue(user.getUid());
                                            if (user.getEmail() != null) {
                                                groupsRef.child(groupName).child("adminEmail").setValue(user.getEmail());
                                            }
                                        }
                                        saveGroupAndInit(groupName);
                                        dialog.dismiss();
                                    }
                                }

                                @Override
                                public void onCancelled(@NonNull DatabaseError error) {}
                            });
                        } else {
                            // אימות סיסמה מול קבוצה קיימת ב-Firebase
                            groupsRef.child(groupName).child("password").addListenerForSingleValueEvent(new ValueEventListener() {
                                @Override
                                public void onDataChange(@NonNull DataSnapshot snapshot) {
                                    if (snapshot.exists()) {
                                        String savedPass = snapshot.getValue(String.class);
                                        if (password.equals(savedPass)) {
                                            saveGroupAndInit(groupName);
                                            dialog.dismiss();
                                        } else {
                                            Toast.makeText(WeeklyScheduleActivity.this, "סיסמה שגויה לקבוצה זו!", Toast.LENGTH_SHORT).show();
                                        }
                                    } else {
                                        Toast.makeText(WeeklyScheduleActivity.this, "הקבוצה אינה קיימת במערכת.", Toast.LENGTH_SHORT).show();
                                    }
                                }

                                @Override
                                public void onCancelled(@NonNull DatabaseError error) {}
                            });
                        }
                    }
                });
            }
        });
        dialog.setCancelable(false);
        dialog.show();
    }

    // עדכון תצוגת קבוצת העבודה ב-UI
    private void updateCurrentGroupUI(final String groupName) {
        if (tvCurrentGroup != null) {
            tvCurrentGroup.setText("קבוצת עבודה: " + groupName);
        }
        checkIfAdmin(new AdminCheckCallback() {
            @Override
            public void onResult(boolean isAdmin) {
                if (tvCurrentGroup != null && groupName != null && groupName.equals(currentGroup)) {
                    if (isAdmin) {
                        tvCurrentGroup.setText("קבוצת עבודה: " + groupName + " (מנהל)");
                    } else {
                        tvCurrentGroup.setText("קבוצת עבודה: " + groupName);
                    }
                }
            }
        });
    }

    // שמירת הקבוצה ב-SharedPreferences ואתחול נתוני הטבלה
    private void saveGroupAndInit(String groupName) {
        SharedPreferences.Editor editor = getSharedPreferences(PREF_NAME, MODE_PRIVATE).edit();
        editor.putString(KEY_GROUP, groupName);
        editor.apply();

        currentGroup = groupName;
        updateCurrentGroupUI(groupName);
        Toast.makeText(this, "התחברת לקבוצה: " + groupName, Toast.LENGTH_SHORT).show();
        initGroupSchedule(groupName);
    }

    // פונקציית התנתקות מהמערכת ומחיקת הקבוצה השמורה
    private void logoutUser() {
        FirebaseAuth.getInstance().signOut();

        SharedPreferences.Editor editor = getSharedPreferences(PREF_NAME, MODE_PRIVATE).edit();
        editor.remove(KEY_GROUP);
        editor.apply();

        Toast.makeText(WeeklyScheduleActivity.this, "התנתקת מהמערכת בהצלחה", Toast.LENGTH_SHORT).show();

        Intent intent = new Intent(WeeklyScheduleActivity.this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    // אתחול חיבור ל-Firebase עבור הקבוצה הנבחרת
    private void initGroupSchedule(String groupName) {
        scheduleRef = rootRef.child("schedule_requests").child(groupName);
        loadRequestsFromFirebase();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            Intent intent = new Intent(WeeklyScheduleActivity.this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    // שליחת בקשת משמרת חדשה לקבוצה הנוכחית
    private void submitShiftRequest() {
        String employeeName = etEmployeeNameReq.getText().toString().trim();
        String dayOfWeek = spinnerDays.getSelectedItem().toString();
        String shiftTime = spinnerShifts.getSelectedItem().toString();

        if (employeeName.equals("")) {
            Toast.makeText(WeeklyScheduleActivity.this, "נא להזין את שם העובד", Toast.LENGTH_SHORT).show();
            return;
        }

        String reqId = scheduleRef.push().getKey();
        if (reqId == null) {
            reqId = String.valueOf(System.currentTimeMillis());
        }

        ScheduleRequestModel request = new ScheduleRequestModel(reqId, employeeName, dayOfWeek, shiftTime, "ממתין לאישור");

        scheduleRef.child(reqId).setValue(request).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                Toast.makeText(WeeklyScheduleActivity.this, "בקשת המשמרת נשלחה בהצלחה!", Toast.LENGTH_SHORT).show();
                etEmployeeNameReq.setText("");
            } else {
                Toast.makeText(WeeklyScheduleActivity.this, "שגיאה בשליחת הבקשה", Toast.LENGTH_SHORT).show();
            }
        });
    }

    // טעינת בקשות המשמרות של הקבוצה הנוכחית מ-Firebase
    private void loadRequestsFromFirebase() {
        if (scheduleRef != null && scheduleListener != null) {
            scheduleRef.removeEventListener(scheduleListener);
        }

        scheduleListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                requestList.clear();
                assignedShiftsMap.clear();

                for (DataSnapshot ds : snapshot.getChildren()) {
                    ScheduleRequestModel req = ds.getValue(ScheduleRequestModel.class);
                    if (req != null) {
                        requestList.add(req);
                        if ("מאושר על ידי מנהל".equals(req.getStatus())) {
                            String key = req.getDayOfWeek().trim() + "_" + req.getShiftTime().trim();
                            assignedShiftsMap.put(key, req.getEmployeeName());
                        }
                    }
                }
                Collections.reverse(requestList);
                adapter.notifyDataSetChanged();
                updatePhysicalTable();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(WeeklyScheduleActivity.this, "שגיאה בטעינת הנתונים", Toast.LENGTH_SHORT).show();
            }
        };

        if (scheduleRef != null) {
            scheduleRef.addValueEventListener(scheduleListener);
        }
    }

    // עדכון הטבלה הפיזית (פנוי / תפוס)
    private void updatePhysicalTable() {
        int childCount = tableWeeklySchedule.getChildCount();
        if (childCount > 1) {
            tableWeeklySchedule.removeViews(1, childCount - 1);
        }

        for (String day : daysOfWeek) {
            TableRow row = new TableRow(this);
            row.setLayoutParams(new TableRow.LayoutParams(TableRow.LayoutParams.MATCH_PARENT, TableRow.LayoutParams.WRAP_CONTENT));
            row.setPadding(4, 8, 4, 8);

            TextView tvDay = new TextView(this);
            tvDay.setText(day);
            tvDay.setTextColor(Color.parseColor("#0F172A"));
            tvDay.setTextSize(14f);
            tvDay.setPadding(8, 8, 8, 8);
            tvDay.setGravity(android.view.Gravity.CENTER);
            row.addView(tvDay);

            TextView tvMorning = new TextView(this);
            String morningKey = day + "_בוקר";
            if (assignedShiftsMap.containsKey(morningKey)) {
                tvMorning.setText("תפוס:\n" + assignedShiftsMap.get(morningKey));
                tvMorning.setTextColor(Color.parseColor("#B91C1C"));
            } else {
                tvMorning.setText("פנוי");
                tvMorning.setTextColor(Color.parseColor("#047857"));
            }
            tvMorning.setTextSize(13f);
            tvMorning.setPadding(8, 8, 8, 8);
            tvMorning.setGravity(android.view.Gravity.CENTER);
            row.addView(tvMorning);

            TextView tvEvening = new TextView(this);
            String eveningKey = day + "_ערב";
            if (assignedShiftsMap.containsKey(eveningKey)) {
                tvEvening.setText("תפוס:\n" + assignedShiftsMap.get(eveningKey));
                tvEvening.setTextColor(Color.parseColor("#B91C1C"));
            } else {
                tvEvening.setText("פנוי");
                tvEvening.setTextColor(Color.parseColor("#047857"));
            }
            tvEvening.setTextSize(13f);
            tvEvening.setPadding(8, 8, 8, 8);
            tvEvening.setGravity(android.view.Gravity.CENTER);
            row.addView(tvEvening);

            tableWeeklySchedule.addView(row);
        }
    }

    private class ScheduleAdapter extends ArrayAdapter<ScheduleRequestModel> {
        public ScheduleAdapter() {
            super(WeeklyScheduleActivity.this, R.layout.item_schedule_request, requestList);
        }

        @NonNull
        @Override
        public View getView(int position, View convertView, @NonNull ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(getContext()).inflate(R.layout.item_schedule_request, parent, false);
            }

            ScheduleRequestModel req = getItem(position);

            TextView tvEmployee = (TextView) convertView.findViewById(R.id.tvReqEmployee);
            TextView tvStatus = (TextView) convertView.findViewById(R.id.tvReqStatus);
            TextView tvDayAndTime = (TextView) convertView.findViewById(R.id.tvReqDayAndTime);

            if (req != null) {
                tvEmployee.setText(req.getEmployeeName());
                tvStatus.setText(req.getStatus());
                tvDayAndTime.setText(req.getDayOfWeek() + " | משמרת: " + req.getShiftTime());

                if (req.getStatus().equals("מאושר על ידי מנהל")) {
                    tvStatus.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
                } else {
                    tvStatus.setTextColor(getResources().getColor(android.R.color.holo_orange_dark));
                }
            }

            return convertView;
        }
    }
}

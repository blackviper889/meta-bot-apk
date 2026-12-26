<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="#0B1120"
    android:orientation="vertical"
    android:padding="6dp">

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:gravity="center_vertical"
        android:orientation="horizontal">

        <TextView
            android:id="@+id/tvActiveMail"
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_weight="1"
            android:ellipsize="end"
            android:maxLines="1"
            android:text="Fish: waiting..."
            android:textColor="#E2E8F0"
            android:textSize="12sp" />

        <Switch
            android:id="@+id/switchUseTempMail"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:checked="true"
            android:text="Fish"
            android:textColor="#E2E8F0" />

        <Button
            android:id="@+id/tvAccountsBadge"
            android:layout_width="wrap_content"
            android:layout_height="34dp"
            android:text="Accounts (0)"
            android:textSize="11sp" />
    </LinearLayout>

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_marginTop="4dp"
        android:orientation="horizontal">

        <Button
            android:id="@+id/btnStart"
            android:layout_width="0dp"
            android:layout_height="36dp"
            android:layout_weight="1"
            android:text="Start" />

        <Button
            android:id="@+id/btnStop"
            android:layout_width="0dp"
            android:layout_height="36dp"
            android:layout_weight="1"
            android:text="Stop" />

        <Button
            android:id="@+id/btnRestart"
            android:layout_width="0dp"
            android:layout_height="36dp"
            android:layout_weight="1"
            android:text="Restart" />
    </LinearLayout>

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_marginTop="4dp"
        android:orientation="horizontal">

        <EditText
            android:id="@+id/etPhoneInput"
            android:layout_width="0dp"
            android:layout_height="38dp"
            android:layout_weight="1"
            android:hint="Phone"
            android:inputType="phone"
            android:textColor="#FFFFFF"
            android:textColorHint="#94A3B8"
            android:textSize="12sp" />

        <EditText
            android:id="@+id/etPasswordInput"
            android:layout_width="0dp"
            android:layout_height="38dp"
            android:layout_weight="1"
            android:hint="Password"
            android:inputType="textPassword"
            android:textColor="#FFFFFF"
            android:textColorHint="#94A3B8"
            android:textSize="12sp" />

        <EditText
            android:id="@+id/etDeviceNameInput"
            android:layout_width="0dp"
            android:layout_height="38dp"
            android:layout_weight="1"
            android:hint="Device"
            android:textColor="#FFFFFF"
            android:textColorHint="#94A3B8"
            android:textSize="12sp" />
    </LinearLayout>

    <!-- 2-Pane Split: Left TempMail | Right Meta (Auth + Accounts Center 2FA/Del) -->
    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_marginTop="4dp"
        android:layout_weight="1"
        android:orientation="horizontal">

        <WebView
            android:id="@+id/webMail"
            android:layout_width="0dp"
            android:layout_height="match_parent"
            android:layout_weight="0.32" />

        <WebView
            android:id="@+id/webMeta"
            android:layout_width="0dp"
            android:layout_height="match_parent"
            android:layout_weight="0.68" />
    </LinearLayout>

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_marginTop="4dp"
        android:orientation="horizontal">

        <Button
            android:id="@+id/btnPanelConsole"
            android:layout_width="0dp"
            android:layout_height="34dp"
            android:layout_weight="1"
            android:text="Console"
            android:textSize="11sp" />

        <Button
            android:id="@+id/btnPanelAccounts"
            android:layout_width="0dp"
            android:layout_height="34dp"
            android:layout_weight="1"
            android:text="Saved Info"
            android:textSize="11sp" />

        <Button
            android:id="@+id/btnCopyLatest"
            android:layout_width="0dp"
            android:layout_height="34dp"
            android:layout_weight="1"
            android:text="Copy"
            android:textSize="11sp" />
    </LinearLayout>

    <ScrollView
        android:id="@+id/scrollConsole"
        android:layout_width="match_parent"
        android:layout_height="96dp"
        android:layout_marginTop="4dp"
        android:background="#020617">

        <TextView
            android:id="@+id/tvConsole"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:padding="6dp"
            android:textColor="#93C5FD"
            android:textSize="11sp" />
    </ScrollView>

    <ScrollView
        android:id="@+id/scrollAccounts"
        android:layout_width="match_parent"
        android:layout_height="96dp"
        android:layout_marginTop="4dp"
        android:background="#020617"
        android:visibility="gone">

        <TextView
            android:id="@+id/tvSavedAccounts"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:padding="6dp"
            android:textColor="#86EFAC"
            android:textSize="11sp" />
    </ScrollView>

    <TextView
        android:id="@+id/tvStepStatus"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_marginTop="4dp"
        android:text="Step 0/8 • Ready"
        android:textColor="#34D399"
        android:textSize="12sp" />

    <ProgressBar
        android:id="@+id/progressStep"
        style="?android:attr/progressBarStyleHorizontal"
        android:layout_width="match_parent"
        android:layout_height="8dp"
        android:max="8" />
</LinearLayout>

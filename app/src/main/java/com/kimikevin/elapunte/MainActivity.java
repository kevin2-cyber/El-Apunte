package com.kimikevin.elapunte;

import android.graphics.Color;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.SystemBarStyle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.splashscreen.SplashScreen;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.kimikevin.elapunte.databinding.ActivityMainBinding;
import com.kimikevin.elapunte.ui.common.DrawerHost;
import com.kimikevin.elapunte.ui.common.DrawerViewModel;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class MainActivity extends AppCompatActivity implements DrawerHost {
    ActivityMainBinding binding;
    private NavController navController;
    private OnBackPressedCallback drawerBackCallback;

    // Drawer header views, from nav_header_main
    private TextView headerTitle;
    private TextView headerSubtitle;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this, SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT));
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        if (navHostFragment == null) return;
        navController = navHostFragment.getNavController();

        setupDrawer();
    }

    private void setupDrawer() {
        // The drawer opens only from the notes list. Other screens have a back arrow instead.
        navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
            int id = destination.getId();
            setDrawerSwipeEnabled(id == R.id.homeFragment);
            binding.navView.setCheckedItem(id == R.id.trashFragment ? R.id.trashFragment : R.id.homeFragment);
        });

        binding.navView.setNavigationItemSelectedListener(this::onDrawerItemSelected);

        // Back closes the drawer first. Enabled only while the drawer is open.
        drawerBackCallback = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                binding.drawerLayout.closeDrawer(GravityCompat.START);
            }
        };
        getOnBackPressedDispatcher().addCallback(this, drawerBackCallback);
        binding.drawerLayout.addDrawerListener(new DrawerLayout.SimpleDrawerListener() {
            @Override
            public void onDrawerOpened(@NonNull View drawerView) {
                drawerBackCallback.setEnabled(true);
            }

            @Override
            public void onDrawerClosed(@NonNull View drawerView) {
                drawerBackCallback.setEnabled(false);
            }
        });

        setupHeader();
        setupLogOut();
        observeCounts();
    }

    private boolean onDrawerItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        binding.drawerLayout.closeDrawer(GravityCompat.START);

        NavDestination current = navController.getCurrentDestination();
        if (current != null && current.getId() == id) return true;

        if (id == R.id.homeFragment) {
            navController.popBackStack(R.id.homeFragment, false);
        } else if (id == R.id.trashFragment) {
            navController.navigate(R.id.trashFragment, null,
                    new NavOptions.Builder().setLaunchSingleTop(true).build());
        }
        return true;
    }

    private void setupHeader() {
        View header = binding.navView.getHeaderView(0);
        headerTitle = header.findViewById(R.id.tv_drawer_title);
        headerSubtitle = header.findViewById(R.id.tv_drawer_subtitle);

        header.findViewById(R.id.drawer_profile_header).setOnClickListener(v -> {
            binding.drawerLayout.closeDrawer(GravityCompat.START);
            // TODO(sign-in epic): open sign-in when signed out, the profile when signed in
            Toast.makeText(this, R.string.sign_in_coming_soon, Toast.LENGTH_SHORT).show();
        });

        // There are no accounts yet, so everyone sees the signed-out header
        renderAccount(null, null);
    }

    /**
     * Shows who is signed in. Pass nulls while signed out: the header then asks them to
     * sign in, and Log out is hidden, since people without an account never see it.
     */
    private void renderAccount(@Nullable String name, @Nullable String email) {
        boolean signedIn = name != null;
        headerTitle.setText(signedIn ? name : getString(R.string.sign_in_prompt));
        headerSubtitle.setText(email);
        headerSubtitle.setVisibility(signedIn && email != null ? View.VISIBLE : View.GONE);
        binding.drawerFooter.setVisibility(signedIn ? View.VISIBLE : View.GONE);
    }

    private void setupLogOut() {
        binding.itemLogOut.setOnClickListener(v ->
                new MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_App_EditorDialog)
                        .setTitle(R.string.log_out_title)
                        .setMessage(R.string.log_out_message)
                        .setNegativeButton(R.string.cancel, (dialog, which) -> dialog.dismiss())
                        .setPositiveButton(R.string.log_out, (dialog, which) -> {
                            binding.drawerLayout.closeDrawer(GravityCompat.START);
                            // TODO(sign-in epic): sign out here; notes stay on the device
                            renderAccount(null, null);
                        })
                        .show());
    }

    private void observeCounts() {
        DrawerViewModel drawerViewModel = new ViewModelProvider(this).get(DrawerViewModel.class);
        drawerViewModel.getNoteCount().observe(this, count -> setItemCount(R.id.homeFragment, count));
        drawerViewModel.getTrashCount().observe(this, count -> setItemCount(R.id.trashFragment, count));
    }

    /** Puts the count at the end of a drawer item, from its actionLayout. */
    private void setItemCount(int itemId, Integer count) {
        MenuItem item = binding.navView.getMenu().findItem(itemId);
        if (item == null) return;
        View actionView = item.getActionView();
        if (actionView instanceof TextView) {
            ((TextView) actionView).setText(count == null ? "" : String.valueOf(count));
        }
    }

    // ---- DrawerHost ----

    @Override
    public void openDrawer() {
        binding.drawerLayout.openDrawer(GravityCompat.START);
    }

    @Override
    public void setDrawerSwipeEnabled(boolean enabled) {
        binding.drawerLayout.setDrawerLockMode(enabled
                ? DrawerLayout.LOCK_MODE_UNLOCKED
                : DrawerLayout.LOCK_MODE_LOCKED_CLOSED);
    }
}

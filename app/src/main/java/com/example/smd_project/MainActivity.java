package com.example.smd_project;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.smd_project.adapters.MainPagerAdapter;
import com.example.smd_project.databinding.ActivityMainBinding;
import com.example.smd_project.fragments.BudgetFragment;
import com.example.smd_project.fragments.CreditFragment;
import com.example.smd_project.fragments.DebitFragment;
import com.example.smd_project.fragments.HomeFragment;
import com.example.smd_project.fragments.ReportsFragment;
import com.example.smd_project.utils.SessionManager;
import com.google.android.material.tabs.TabLayoutMediator;
import com.google.firebase.auth.FirebaseAuth;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private MainPagerAdapter pagerAdapter;
    private SessionManager sessionManager;

    private final String[] tabTitles = new String[]{"Home", "Debit", "Credit", "Budget", "Reports"};
    private final int[] tabIcons = new int[]{
            R.drawable.ic_home,
            R.drawable.ic_debit,
            R.drawable.ic_credit,
            R.drawable.ic_budget,
            R.drawable.ic_reports
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new SessionManager(this);

        if (sessionManager.getUserName() != null && !sessionManager.getUserName().isEmpty()) {
            binding.tvUserWelcome.setText("Hi, " + sessionManager.getUserName());
        }

        setupViewPagerAndTabs();

        binding.btnLogout.setOnClickListener(v -> showLogoutDialog());
    }

    private void setupViewPagerAndTabs() {
        pagerAdapter = new MainPagerAdapter(this);
        binding.viewPager.setAdapter(pagerAdapter);
        binding.viewPager.setOffscreenPageLimit(4);

        new TabLayoutMediator(binding.tabLayout, binding.viewPager, (tab, position) -> {
            tab.setText(tabTitles[position]);
            tab.setIcon(tabIcons[position]);
        }).attach();
    }

    private void showLogoutDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to log out?")
                .setPositiveButton("Logout", (dialog, which) -> performLogout())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void performLogout() {
        FirebaseAuth.getInstance().signOut();
        sessionManager.logout();
        Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show();
        startActivity(new Intent(MainActivity.this, LoginActivity.class));
        finish();
    }

    public void refreshTabs() {
        for (int i = 0; i < pagerAdapter.getItemCount(); i++) {
            switch (i) {
                case 0:
                    HomeFragment homeFragment = (HomeFragment) pagerAdapter.getFragment(0);
                    if (homeFragment != null && homeFragment.isAdded()) homeFragment.refreshData();
                    break;
                case 1:
                    DebitFragment debitFragment = (DebitFragment) pagerAdapter.getFragment(1);
                    if (debitFragment != null && debitFragment.isAdded()) debitFragment.refreshData();
                    break;
                case 2:
                    CreditFragment creditFragment = (CreditFragment) pagerAdapter.getFragment(2);
                    if (creditFragment != null && creditFragment.isAdded()) creditFragment.refreshData();
                    break;
                case 3:
                    BudgetFragment budgetFragment = (BudgetFragment) pagerAdapter.getFragment(3);
                    if (budgetFragment != null && budgetFragment.isAdded()) budgetFragment.refreshData();
                    break;
                case 4:
                    ReportsFragment reportsFragment = (ReportsFragment) pagerAdapter.getFragment(4);
                    if (reportsFragment != null && reportsFragment.isAdded()) reportsFragment.refreshData();
                    break;
            }
        }
    }
}

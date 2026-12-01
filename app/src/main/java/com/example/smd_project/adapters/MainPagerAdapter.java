package com.example.smd_project.adapters;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.example.smd_project.fragments.BudgetFragment;
import com.example.smd_project.fragments.CreditFragment;
import com.example.smd_project.fragments.DebitFragment;
import com.example.smd_project.fragments.HomeFragment;
import com.example.smd_project.fragments.ReportsFragment;

public class MainPagerAdapter extends FragmentStateAdapter {

    private final Fragment[] fragments = new Fragment[]{
            new HomeFragment(),
            new DebitFragment(),
            new CreditFragment(),
            new BudgetFragment(),
            new ReportsFragment()
    };

    public MainPagerAdapter(@NonNull FragmentActivity fragmentActivity) {
        super(fragmentActivity);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        return fragments[position];
    }

    @Override
    public int getItemCount() {
        return fragments.length;
    }

    public Fragment getFragment(int position) {
        if (position >= 0 && position < fragments.length) {
            return fragments[position];
        }
        return null;
    }
}

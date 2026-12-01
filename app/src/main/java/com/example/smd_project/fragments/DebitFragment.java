package com.example.smd_project.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.smd_project.databinding.FragmentDebitBinding;

public class DebitFragment extends Fragment {

    private FragmentDebitBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentDebitBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    public void refreshData() {
        // To be implemented in Day 2
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

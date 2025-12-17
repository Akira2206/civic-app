package com.example.civicissuesystem.di

import com.example.civicissuesystem.feature.auth.ui.AuthViewModel
import com.example.civicissuesystem.feature.reports.ui.CreateReportViewModel
import com.example.civicissuesystem.feature.reports.ui.MyReportsViewModel
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    viewModel { MyReportsViewModel() }
    viewModel { CreateReportViewModel(get()) }
    viewModel { AuthViewModel() }
}

package com.cleanphoto.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.cleanphoto.app.R

@Composable
fun ReviewScreen(onBackToOnboarding: () -> Unit) {
    Scaffold(topBar = { TopAppBar(title = { Text(text = stringResource(id = R.string.review_title)) }) }) { _ ->
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = "这里是审阅页（占位）")
            Button(onClick = onBackToOnboarding) {
                Text(text = "返回权限引导用于测试")
            }
        }
    }
}

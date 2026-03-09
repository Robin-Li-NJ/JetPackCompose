package com.lahsuak.apps.jetpackcomposebasic

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

class MainActivity : ComponentActivity() {

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val webViewRef = remember { mutableStateOf<WebView?>(null) }
            Column(modifier = Modifier.fillMaxSize()) {
                Button(
                    onClick = { webViewRef.value?.reload() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Refresh")
                }

                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    factory = { context ->
                        WebView(context).apply {
                            webViewRef.value = this
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            settings.javaScriptEnabled = true
                            webViewClient = WebViewClient()
                            loadUrl("https://y.qq.com/n2/m/basic/client/carvip/vip_center/index.html?aid=music.car.sdk.basic.vip.android&cOrder=&carid=2000000262&sg=584d98497a4aa81b&tab1=svip&tab2=cjhy&token=T_M_P_63B12L_W5czryihanDHvU9_2wcFhck7YYW-UROJYUnRQKHdSXv0SW8SHOqToNNoCgbxNOxSQcqe2UfPtK&tokenuin=7eCioiEF7iSl&ts=1768445477&vcbiz=2000000262")
                        }
                    }
                )
            }
        }
    }
}

private const val TAG = "MainActivity"

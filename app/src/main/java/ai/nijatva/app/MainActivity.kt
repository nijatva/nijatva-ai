package ai.nijatva.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import ai.nijatva.app.ui.NijatvaApp
import ai.nijatva.app.ui.NijatvaViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: NijatvaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NijatvaApp(viewModel)
        }
    }
}

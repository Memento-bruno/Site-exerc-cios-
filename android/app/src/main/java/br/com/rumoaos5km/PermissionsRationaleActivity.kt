package br.com.rumoaos5km

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.rumoaos5km.ui.theme.RumoTheme

/**
 * Tela que o Health Connect abre quando o usuário toca em "política de privacidade"
 * no pedido de permissão. Sem ela, o Android não mostra o pedido.
 */
class PermissionsRationaleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RumoTheme {
                Surface(Modifier.fillMaxSize()) {
                    Column(
                        Modifier.systemBarsPadding().padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Como o Fullsterkur usa seus dados", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "O app só lê os dados do Health Connect (passos, calorias, sono, frequência cardíaca, " +
                                "oxigênio, peso e composição corporal) para montar o resumo da primeira página.",
                        )
                        Text("Nada sai do seu celular: não há servidor, conta nem envio para terceiros.")
                        Text("Você pode tirar o acesso quando quiser em Configurações → Health Connect.")
                        Button(onClick = { finish() }) { Text("Entendi") }
                    }
                }
            }
        }
    }
}

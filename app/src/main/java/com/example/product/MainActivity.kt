package com.example.product

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Delete
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.toObject
import java.util.UUID

// Data class Product
data class Product(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val type: String = "",
    val price: String = "",
    val imageUrl: String = ""
)

val PrimaryBlue = Color(0xFF1E88E5)
val LightYellow = Color(0xFFFFF3E0)
val LightRed = Color(0xFFFFEBEE)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        try { FirebaseApp.initializeApp(this) }
        catch (e: Exception) { Log.e("Firebase", "Firebase init error:", e) }

        setContent {
            MaterialTheme(
                colors = lightColors(
                    primary = PrimaryBlue,
                    onPrimary = Color.White,
                    background = Color.White,
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    ProductManagementScreen()
                }
            }
        }
    }
}

@Composable
fun ProductManagementScreen() {
    val context = LocalContext.current
    val db = remember { FirebaseFirestore.getInstance() }
    val products = remember { mutableStateListOf<Product>() }

    var productName by remember { mutableStateOf("") }
    var productType by remember { mutableStateOf("") }
    var productPrice by remember { mutableStateOf("") }
    var productImageUrl by remember { mutableStateOf("") }

    var isEditing by remember { mutableStateOf(false) }
    var currentProductEdit by remember { mutableStateOf<Product?>(null) }

    val buttonText = if (isEditing) "CẬP NHẬT SẢN PHẨM" else "THÊhM SẢN PHẨM"

    // Lắng nghe Firestore
    DisposableEffect(Unit) {
        val listener: ListenerRegistration = db.collection("products")
            .addSnapshotListener { snapshot, _ ->
                if (snapshot != null) {
                    products.clear()
                    for (doc in snapshot.documents) {
                        val product = doc.toObject<Product>()?.copy(id = doc.id)
                        if (product != null) products.add(product)
                    }
                }
            }
        onDispose { listener.remove() }
    }

    fun reset() {
        productName = ""
        productType = ""
        productPrice = ""
        productImageUrl = ""
        isEditing = false
        currentProductEdit = null
    }

    fun save() {
        if (productName.isBlank() || productType.isBlank() || productPrice.isBlank() || productImageUrl.isBlank()) {
            Toast.makeText(context, "Vui lòng điền đủ thông tin!", Toast.LENGTH_SHORT).show()
            return
        }

        val p = Product(name = productName, type = productType, price = productPrice, imageUrl = productImageUrl)

        if (isEditing && currentProductEdit != null) {
            db.collection("products").document(currentProductEdit!!.id)
                .set(p)
                .addOnSuccessListener {
                    Toast.makeText(context, "Đã cập nhật!", Toast.LENGTH_SHORT).show()
                    reset()
                }
        } else {
            db.collection("products").add(p)
                .addOnSuccessListener {
                    Toast.makeText(context, "Đã thêm!", Toast.LENGTH_SHORT).show()
                    reset()
                }
        }
    }

    fun delete(p: Product) {
        db.collection("products").document(p.id).delete()
        if (currentProductEdit?.id == p.id) reset()
    }

    fun edit(p: Product) {
        isEditing = true
        currentProductEdit = p
        productName = p.name
        productType = p.type
        productPrice = p.price
        productImageUrl = p.imageUrl
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Dữ liệu sản phẩm", fontWeight = FontWeight.Bold, fontSize = 20.sp) },
                backgroundColor = Color.White,
                elevation = 4.dp
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            InputForm(
                productName, { productName = it },
                productType, { productType = it },
                productPrice, { productPrice = it },
                productImageUrl, { productImageUrl = it },
                { save() },
                buttonText
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text("Danh sách sản phẩm:", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)

            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(products) { p ->
                    ProductListItem(p, { edit(p) }, { delete(p) })
                }
            }
        }
    }
}

@Composable
fun InputForm(
    name: String, onName: (String) -> Unit,
    type: String, onType: (String) -> Unit,
    price: String, onPrice: (String) -> Unit,
    imageUrl: String, onImageUrl: (String) -> Unit,
    onSave: () -> Unit,
    buttonText: String
) {
    Column {
        CustomTextField(name, onName, "Tên sản phẩm")
        Spacer(Modifier.height(8.dp))
        CustomTextField(type, onType, "Loại sản phẩm")
        Spacer(Modifier.height(8.dp))
        CustomTextField(price, onPrice, "Giá", price = true)
        Spacer(Modifier.height(8.dp))
        CustomTextField(imageUrl, onImageUrl, "URL ảnh sản phẩm")
        Spacer(Modifier.height(16.dp))

        Button(
            onClick = onSave,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(backgroundColor = PrimaryBlue)
        ) {
            Text(buttonText, color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun CustomTextField(value: String, onChange: (String) -> Unit, hint: String, price: Boolean = false) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        placeholder = { Text(hint, color = Color.LightGray) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (price) KeyboardType.Number else KeyboardType.Text)
    )
}

@Composable
fun ProductListItem(p: Product, edit: () -> Unit, delete: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color.White).padding(10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Ảnh sản phẩm
        Image(
            painter = rememberAsyncImagePainter(p.imageUrl),
            contentDescription = p.name,
            modifier = Modifier.size(60.dp).clip(RoundedCornerShape(8.dp))
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column {
            Text("Tên: ${p.name}", fontWeight = FontWeight.SemiBold)
            Text("Giá: ${p.price} VNĐ", color = Color.Gray)
            Text("Loại: ${p.type}", color = Color.Gray)
        }

        Row {
            IconButton(onClick = edit, modifier = Modifier.background(LightYellow, RoundedCornerShape(6.dp))) {
                Icon(Icons.Default.Create, "", tint = Color(0xFFFFA000))
            }
            Spacer(Modifier.width(8.dp))
            IconButton(onClick = delete, modifier = Modifier.background(LightRed, RoundedCornerShape(6.dp))) {
                Icon(Icons.Default.Delete, "", tint = Color(0xFFD32F2F))
            }
        }
    }
}

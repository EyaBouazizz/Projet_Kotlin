package com.eya.smartshop.product

import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

import androidx.compose.foundation.Canvas
import androidx.lifecycle.viewmodel.compose.viewModel
import com.eya.smartshop.viewmodel.ProductViewModel

import androidx.compose.ui.platform.LocalContext
import com.eya.smartshop.utils.CsvExporter
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.ui.draw.clip
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductScreen(
    modifier: Modifier = Modifier,
    viewModel: ProductViewModel = viewModel(),
    userRole: String = "user",
    cartViewModel: com.eya.smartshop.viewmodel.CartViewModel? = null,
    onNavigateToCart: () -> Unit = {},
    onNavigateToOrders: () -> Unit = {},
    onNavigateToMyOrders: () -> Unit = {},
    onNavigateToDashboard: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    onNavigateToFavorites: () -> Unit = {},
    onProductClick: (String) -> Unit = {},
    onLogout: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    
    // Observe Data from ViewModel
    val products by viewModel.allProducts.collectAsState(initial = emptyList())
    
    // Search & Filter State
    var searchQuery by remember { mutableStateOf("") }
    val categories = listOf("All", "Low Stock", "Most Popular", "Electronics", "Groceries", "Clothing", "Home", "Other")
    val displayCategories = if (userRole == "admin") categories else categories.filter { it != "Low Stock" }
    var selectedCategory by remember { mutableStateOf("All") }

    // Filtered Products
    val filteredProducts = products.filter { product ->
        val matchesSearch = product.name.contains(searchQuery, ignoreCase = true) || searchQuery.isBlank()
        val matchesCategory = when (selectedCategory) {
            "All" -> true
            "Low Stock" -> product.quantity < 10
            "Most Popular" -> product.reviewCount > 0 // Simple logic: reviewed products are popular
            else -> product.category == selectedCategory
        }
        matchesSearch && matchesCategory
    }.let { filtered ->
        if (selectedCategory == "Most Popular") {
            filtered.sortedByDescending { it.rating }
        } else {
            filtered.sortedBy { it.name }
        }
    }

    // Dialog State
    var showDialog by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }

    // Theme Colors
    val primaryColor = Color(0xFF6C63FF)
    val backgroundColor = Color(0xFFF5F5F5)

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = Color.White,
                drawerContentColor = Color.Black
            ) {
                // Beautiful Custom Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(primaryColor, Color(0xFF8B85FF))
                            )
                        ),
                    contentAlignment = Alignment.BottomStart
                ) {
                    Column(modifier = Modifier.padding(24.dp)) {
                        Icon(
                            Icons.Default.Inventory2, 
                            contentDescription = null, 
                            tint = Color.White, 
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            "SmartShop", 
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        val currentUser = FirebaseAuth.getInstance().currentUser
                        Text(
                            currentUser?.email ?: "Management System", 
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                NavigationDrawerItem(
                    label = { Text("Inventory", fontWeight = FontWeight.Medium) },
                    selected = true,
                    onClick = { scope.launch { drawerState.close() } },
                    icon = { Icon(Icons.Default.Inventory, null) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                    colors = NavigationDrawerItemDefaults.colors(selectedContainerColor = primaryColor.copy(alpha = 0.1f), selectedIconColor = primaryColor, selectedTextColor = primaryColor)
                )

                NavigationDrawerItem(
                    label = { Text("My Profile", fontWeight = FontWeight.Medium) },
                    selected = false,
                    onClick = { 
                        scope.launch { drawerState.close() }
                        onNavigateToProfile() 
                    },
                    icon = { Icon(Icons.Default.Person, null) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )

                if (userRole == "user") {
                    NavigationDrawerItem(
                        label = { Text("Favorites", fontWeight = FontWeight.Medium) },
                        selected = false,
                        onClick = { 
                            scope.launch { drawerState.close() }
                            onNavigateToFavorites()
                        },
                        icon = { Icon(Icons.Default.Favorite, null) },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )
                }

                NavigationDrawerItem(
                    label = { Text("Logout", fontWeight = FontWeight.Medium) },
                    selected = false,
                    onClick = { 
                        scope.launch { drawerState.close() }
                        onLogout() 
                    },
                    icon = { Icon(Icons.Default.ExitToApp, null) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )

                if (userRole == "admin") {
                    Divider(modifier = Modifier.padding(vertical = 8.dp))
                    Text("Admin Tools", modifier = Modifier.padding(start = 28.dp, bottom = 8.dp), style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                    
                    NavigationDrawerItem(
                        label = { Text("App Dashboard", fontWeight = FontWeight.Medium) },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onNavigateToDashboard()
                        },
                        icon = { Icon(Icons.Default.Inventory2, null) },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )

                    NavigationDrawerItem(
                        label = { Text("Customer Orders", fontWeight = FontWeight.Medium) },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onNavigateToOrders()
                        },
                        icon = { Icon(Icons.Default.ShoppingCart, null) },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )
                } else {
                    Divider(modifier = Modifier.padding(vertical = 8.dp))
                    NavigationDrawerItem(
                        label = { Text("My Orders", fontWeight = FontWeight.Medium) },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onNavigateToMyOrders()
                        },
                        icon = { Icon(Icons.Default.ShoppingCart, null) },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )
                }
            }
        }
    ) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = backgroundColor,
            floatingActionButton = {
                if (userRole == "admin") {
                    FloatingActionButton(
                        onClick = { 
                            editingProduct = null
                            showDialog = true 
                        },
                        containerColor = primaryColor,
                        contentColor = Color.White
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add Product")
                    }
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
            ) {
                // Header with Search
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(primaryColor, Color(0xFF8B85FF))
                            ),
                            shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
                        )
                        .padding(24.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                    Icon(Icons.Default.Menu, contentDescription = "Menu", tint = Color.White)
                                }
                                Text(
                                    text = "Inventory",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (userRole == "user") {
                                    IconButton(onClick = onNavigateToCart) {
                                        Icon(Icons.Default.ShoppingCart, contentDescription = "Cart", tint = Color.White)
                                    }
                                }
                                if (userRole == "admin") {
                                    IconButton(onClick = { CsvExporter.exportProductsToCsv(context, products) }) {
                                        Icon(Icons.Default.Share, contentDescription = "Export CSV", tint = Color.White)
                                    }
                                }
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))

                        // Search Bar
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search products...", color = Color.White.copy(0.7f)) },
                            leadingIcon = { Icon(Icons.Default.Search, null, tint = Color.White) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.White,
                                unfocusedBorderColor = Color.White.copy(0.5f),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                cursorColor = Color.White
                            ),
                            singleLine = true
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                        
                        // Categories
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            displayCategories.forEach { category ->
                                FilterChip(
                                    selected = selectedCategory == category,
                                    onClick = { selectedCategory = category },
                                    label = { Text(category) },
                                    modifier = Modifier.padding(end = 8.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color.White,
                                        selectedLabelColor = primaryColor,
                                        containerColor = primaryColor.copy(alpha = 0.8f),
                                        labelColor = Color.White
                                    )
                                )
                            }
                        }
                    }
                }

                // Removed Stats Card (Moved to Dashboard only)

                // Product List
                if (filteredProducts.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No products found.", color = Color.Gray)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 80.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredProducts) { product ->
                            ProductItem(
                                product = product,
                                onEdit = { 
                                    editingProduct = product
                                    showDialog = true
                                },
                                onDelete = { 
                                    viewModel.deleteProduct(product)
                                    android.widget.Toast.makeText(context, "Product deleted", android.widget.Toast.LENGTH_SHORT).show()
                                },
                                primaryColor = primaryColor,
                                isUser = userRole == "user",
                                onAddToCart = { 
                                    cartViewModel?.addToCart(product)
                                    android.widget.Toast.makeText(context, "${product.name} added to cart! 🛒", android.widget.Toast.LENGTH_SHORT).show()
                                },
                                onClick = { onProductClick(product.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        ProductDialog(
            productToEdit = editingProduct,
            onDismiss = { showDialog = false },
            onSave = { name, quantity, price, category, imageUri ->
                if (editingProduct != null) {
                    // Edit existing
                    val updatedProduct = editingProduct!!.copy(
                        name = name,
                        quantity = quantity,
                        price = price,
                        category = category,
                        imageUri = imageUri
                    )
                    viewModel.updateProduct(updatedProduct)
                } else {
                    // Add new
                    viewModel.addProduct(name, quantity, price, category, imageUri)
                }
                showDialog = false
            },
            primaryColor = primaryColor
        )
    }
}

@SuppressLint("DefaultLocale")
@Composable
fun ProductItem(
    product: Product,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    primaryColor: Color,
    isUser: Boolean = false,
    onAddToCart: () -> Unit = {},
    onClick: () -> Unit = {}
) {
    Card(
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Product Image
            if (product.imageUri != null) {
               AsyncImage(
                   model = product.imageUri,
                   contentDescription = null,
                   modifier = Modifier
                       .size(80.dp)
                       .clip(RoundedCornerShape(8.dp)),
                   contentScale = ContentScale.Crop
               )
            } else {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .background(Color.LightGray, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Image, contentDescription = null, tint = Color.White)
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                // Category Tag
                Surface(
                    color = primaryColor.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = product.category,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = primaryColor
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = primaryColor.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "Qty: ${product.quantity}",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            color = primaryColor,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    
                    // Low Stock Alert
                    if (!isUser && product.quantity < 10) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(Icons.Default.Warning, contentDescription = "Low Stock", tint = Color(0xFFFF5252), modifier = Modifier.size(16.dp))
                        Text("Low Stock", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFF5252), modifier = Modifier.padding(start = 4.dp))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "$${String.format("%.2f", product.price)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFF4CAF50),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            
            Row {
                if (isUser) {
                    IconButton(onClick = onAddToCart) {
                        Icon(Icons.Default.ShoppingCart, contentDescription = "Add to Cart", tint = primaryColor)
                    }
                } else {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit", tint = Color.Gray)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFFF5252))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDialog(
    productToEdit: Product?,
    onDismiss: () -> Unit,
    onSave: (String, Int, Double, String, String?) -> Unit,
    primaryColor: Color
) {
    var name by remember { mutableStateOf(productToEdit?.name ?: "") }
    var quantityStr by remember { mutableStateOf(productToEdit?.quantity?.toString() ?: "") }
    var priceStr by remember { mutableStateOf(productToEdit?.price?.toString() ?: "") }
    var category by remember { mutableStateOf(productToEdit?.category ?: "General") }
    var imageUri by remember { mutableStateOf(productToEdit?.imageUri) }
    var error by remember { mutableStateOf<String?>(null) }
    var expanded by remember { mutableStateOf(false) }
    
    val categories = listOf("General", "Electronics", "Groceries", "Clothing", "Home", "Other")

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let { imageUri = it.toString() }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (productToEdit == null) "Add Product" else "Edit Product",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = primaryColor
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Image Picker
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .background(Color.LightGray.copy(alpha = 0.3f), CircleShape)
                        .border(1.dp, primaryColor, CircleShape)
                        .clickable { launcher.launch("image/*") }
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (imageUri != null) {
                        AsyncImage(
                            model = imageUri,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Image, null, tint = Color.Gray)
                            Text("Add Photo", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                
                // Category Dropdown
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        categories.forEach { item ->
                            DropdownMenuItem(
                                text = { Text(text = item) },
                                onClick = {
                                    category = item
                                    expanded = false
                                }
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Product Name") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = quantityStr,
                    onValueChange = { quantityStr = it },
                    label = { Text("Quantity") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = priceStr,
                    onValueChange = { priceStr = it },
                    label = { Text("Price") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                if (error != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = error!!, color = MaterialTheme.colorScheme.error)
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = Color.Gray)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val qty = quantityStr.toIntOrNull()
                            val prc = priceStr.toDoubleOrNull()

                            if (name.isBlank()) {
                                error = "Name cannot be empty"
                            } else if (qty == null || qty < 0) {
                                error = "Invalid quantity"
                            } else if (prc == null || prc <= 0) {
                                error = "Price must be > 0"
                            } else {
                                onSave(name, qty, prc, category, imageUri)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = primaryColor),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }
}

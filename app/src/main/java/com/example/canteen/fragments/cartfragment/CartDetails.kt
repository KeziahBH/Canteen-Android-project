@file:OptIn(ExperimentalComposeUiApi::class)

package com.example.canteen.fragments.cartfragment

import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.fragment.findNavController
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.canteen.R
import com.example.canteen.components.showAlert
import com.example.canteen.models.Cart
import com.example.canteen.models.Order
import com.example.canteen.utilities.Constants
import com.example.canteen.utilities.getPreferenceManager
import com.example.canteen.utilities.showToast
import com.example.canteen.viewmodels.CartViewModel
import com.example.canteen.viewmodels.OrderViewModel
import com.example.composetutorialsample.ui.theme.LightBlue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.util.Locale

@SuppressLint("RememberReturnType")
@OptIn(ExperimentalMaterialApi::class, ExperimentalFoundationApi::class)
@Composable
fun CartDetail(
    cartViewModel: CartViewModel,
    orderViewModel: OrderViewModel,
    fragment: CartFragment
) {
    val cartList by cartViewModel.cartListLiveData.observeAsState(emptyList())
    val scope = rememberCoroutineScope()
    val drawerState = rememberBottomDrawerState(BottomDrawerValue.Closed)
    val keyboardController = LocalSoftwareKeyboardController.current

    val totalAmount = cartList.sumOf { cart ->
        val price = cart.goods?.price?.toDoubleOrNull() ?: 0.0
        price * cart.num
    }
    val totalItems = cartList.sumOf { it.num }

    BottomDrawer(
        drawerState = drawerState,
        gesturesEnabled = false,
        content = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colorResource(id = R.color.background))
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 4.dp),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    items(items = cartList, key = { it.goodsId }) { cart ->
                        ItemCart(
                            modifier = Modifier
                                .padding(vertical = 1.dp)
                                .animateItemPlacement(),
                            cartViewModel = cartViewModel,
                            cart = cart
                        )
                    }
                }

                BottomCheckoutBar(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter),
                    totalItems = totalItems,
                    totalAmount = totalAmount,
                    onBackToMenu = {
                        fragment.findNavController().navigate(R.id.homeFragment)
                    },
                    onConfirmClick = {
                        orderViewModel.getMessQueue()
                        scope.launch { drawerState.expand() }
                    }
                )
            }
        },
        drawerContent = {
            DrawerContent(
                keyboardController = keyboardController,
                scope = scope,
                drawerState = drawerState,
                orderViewModel = orderViewModel,
                totalItems = totalItems,
                totalAmount = totalAmount,
                onAddOrder = { order ->
                    orderViewModel.insertOrder(order) {
                        cartViewModel.clearLocalCart()
                        keyboardController?.hide()
                        scope.launch { drawerState.close() }
                    }
                }
            )
        }
    )
}

@OptIn(ExperimentalMaterialApi::class)
@Composable
private fun ItemCart(
    cartViewModel: CartViewModel,
    cart: Cart,
    modifier: Modifier = Modifier
) {
    val dismissState = rememberDismissState()
    if (dismissState.isDismissed(DismissDirection.EndToStart)) {
        LaunchedEffect(cart.goodsId) {
            cartViewModel.deleteCart(cart = cart)
        }
    }
    SwipeToDismiss(
        state = dismissState,
        modifier = modifier,
        directions = setOf(DismissDirection.EndToStart),
        dismissThresholds = { FractionalThreshold(0.5f) },
        background = {
            dismissState.dismissDirection ?: return@SwipeToDismiss
            val color by animateColorAsState(
                when (dismissState.targetValue) {
                    DismissValue.Default -> Color.LightGray
                    DismissValue.DismissedToEnd -> Color.Green
                    DismissValue.DismissedToStart -> Color.Red
                }
            )
            val scale by animateFloatAsState(
                if (dismissState.targetValue == DismissValue.Default) 0.75f else 1f
            )

            Box(
                Modifier
                    .padding(vertical = 4.dp, horizontal = 8.dp)
                    .fillMaxSize()
                    .background(color, shape = RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.CenterEnd
            ) {
                androidx.compose.material.Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete",
                    modifier = Modifier
                        .scale(scale)
                        .size(28.dp)
                )
            }
        },
        dismissContent = {
            Card(
                backgroundColor = LightBlue,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp, horizontal = 8.dp),
                elevation = animateDpAsState(
                    if (dismissState.dismissDirection != null) 4.dp else 1.dp
                ).value
            ) {
                ItemCardContent(cart, cartViewModel)
            }
        }
    )
}

@OptIn(ExperimentalMaterialApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun DrawerContent(
    keyboardController: SoftwareKeyboardController?,
    scope: CoroutineScope,
    drawerState: BottomDrawerState,
    orderViewModel: OrderViewModel,
    totalItems: Int,
    totalAmount: Double,
    onAddOrder: (order: Order) -> Unit
) {
    val context: Context = LocalContext.current
    val prefs = remember { context.getPreferenceManager() }
    val messQueue by orderViewModel.messQueueLiveData.observeAsState()

    var selectedMode by remember { mutableStateOf("Mess Queue Pickup") }
    var address by remember { mutableStateOf("Mess Counter Pickup") }
    var phoneNumber by remember { mutableStateOf(prefs.getString(Constants.KEY_PHONE) ?: "") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                colorResource(id = R.color.background),
                shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
            )
    ) {
        IconButton(
            modifier = Modifier.align(Alignment.TopEnd),
            onClick = {
                keyboardController?.hide()
                scope.launch { drawerState.close() }
            }
        ) {
            Icon(imageVector = Icons.Default.Close, contentDescription = "Close Drawer")
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(top = 44.dp, start = 20.dp, end = 20.dp)
        ) {
            Text(
                text = "Confirm Mess Queue Order",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            val waitText = messQueue?.let {
                "Queue: ${it.waitingCount + it.preparingCount} active (~${it.estimatedWaitMinutes} min wait)"
            } ?: "Live Mess Queue token will be assigned"
            Text(
                text = "$totalItems item(s) • Total: ₹${String.format(Locale.US, "%.2f", totalAmount)}\n$waitText",
                fontSize = 13.sp,
                color = Color.DarkGray
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedMode == "Mess Queue Pickup",
                    onClick = {
                        selectedMode = "Mess Queue Pickup"
                        if (address.isBlank() || address.startsWith("Hostel")) {
                            address = "Mess Counter Pickup"
                        }
                    },
                    label = { Text("Mess Counter Pickup") }
                )
                FilterChip(
                    selected = selectedMode == "Hostel Delivery",
                    onClick = {
                        selectedMode = "Hostel Delivery"
                        if (address == "Mess Counter Pickup") {
                            address = ""
                        }
                    },
                    label = { Text("Hostel / Room") }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = address,
                modifier = Modifier.fillMaxWidth(),
                label = {
                    Text(
                        text = if (selectedMode == "Mess Queue Pickup")
                            "Pickup Note / Table"
                        else
                            "Hostel / Room Address"
                    )
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                onValueChange = { address = it }
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = phoneNumber,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(text = "Phone Number") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Done
                ),
                onValueChange = { phoneNumber = it }
            )
            Spacer(modifier = Modifier.height(16.dp))

            if (orderViewModel.isPlacingOrder) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(onClick = {
                        scope.launch {
                            keyboardController?.hide()
                            drawerState.close()
                        }
                    }) {
                        Text(text = "Cancel")
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(onClick = {
                        val cleanAddress = address.trim()
                        val cleanPhone = phoneNumber.trim()
                        if (cleanAddress.isEmpty()) {
                            "Please enter pickup note or delivery address".showToast()
                            return@Button
                        }
                        if (cleanPhone.length < 6) {
                            "Please enter a valid phone number".showToast()
                            return@Button
                        }
                        val userid = prefs.getString(Constants.KEY_USER_ID)
                        if (userid.isNullOrBlank()) {
                            "Please sign in first".showToast()
                            return@Button
                        }
                        prefs.putString(Constants.KEY_PHONE, cleanPhone)
                        val order = Order(
                            userid = userid,
                            address = cleanAddress,
                            phone = cleanPhone,
                            orderType = selectedMode
                        )
                        onAddOrder(order)
                    }) {
                        Text(text = "Place Order in Mess Q")
                    }
                }
            }
        }
    }
}

@Composable
fun BottomCheckoutBar(
    modifier: Modifier,
    totalItems: Int,
    totalAmount: Double,
    onBackToMenu: () -> Unit,
    onConfirmClick: () -> Unit
) {
    var openDialog by remember { mutableStateOf(false) }
    if (openDialog) {
        showAlert(
            text = "Place order of ₹${String.format(Locale.US, "%.2f", totalAmount)} into the Mess Queue?",
            onConfirmClick = onConfirmClick
        ) { openDialog = false }
    }
    Surface(
        modifier = modifier,
        elevation = 8.dp,
        color = Color.White
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "$totalItems item(s)",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
                Text(
                    text = "₹${String.format(Locale.US, "%.2f", totalAmount)}",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onBackToMenu) {
                    Text(text = "Menu")
                }
                Button(onClick = { openDialog = true }) {
                    Text(text = "Order from Mess Q")
                }
            }
        }
    }
}

@Composable
private fun ItemCardContent(cart: Cart, cartViewModel: CartViewModel) {
    var expanded by remember { mutableStateOf(false) }
    val goods = cart.goods

    Column(
        modifier = Modifier
            .padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 4.dp)
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GoodsImage(url = goods?.thumbnail ?: "")
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 10.dp)
            ) {
                Text(
                    text = goods?.name ?: cart.goodsId,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                if (!goods?.place.isNullOrBlank()) {
                    Text(
                        text = goods!!.place,
                        fontSize = 12.sp,
                        color = Color.DarkGray
                    )
                }
                GoodsPrice(cart)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        if (cart.num > 1) {
                            cartViewModel.updateCart(cart.copy(num = cart.num - 1))
                        } else {
                            cartViewModel.deleteCart(cart)
                        }
                    }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_minus),
                            contentDescription = "Minus"
                        )
                    }
                    Text(
                        text = "${cart.num}",
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    IconButton(onClick = {
                        cartViewModel.updateCart(cart.copy(num = cart.num + 1))
                    }) {
                        Icon(imageVector = Icons.Filled.Add, contentDescription = "Add")
                    }
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                IconButton(onClick = { cartViewModel.deleteCart(cart) }) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Remove item",
                        tint = Color(0xFFD32F2F)
                    )
                }
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(
                        imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (expanded) {
                            stringResource(R.string.show_less)
                        } else {
                            stringResource(R.string.show_more)
                        }
                    )
                }
            }
        }

        if (expanded && !goods?.content.isNullOrBlank()) {
            Text(
                text = goods!!.content,
                modifier = Modifier.padding(top = 8.dp, end = 12.dp),
                fontSize = 13.sp
            )
        }
    }
}

@Composable
fun GoodsPrice(cart: Cart) {
    val unitPrice = cart.goods?.price?.toFloatOrNull() ?: 0f
    val totalPrice = unitPrice * cart.num
    Text(
        text = "₹${String.format(Locale.US, "%.2f", unitPrice)} × ${cart.num} = ₹${String.format(Locale.US, "%.2f", totalPrice)}",
        style = MaterialTheme.typography.body2,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
fun GoodsImage(url: String) {
    val imageURL = if (url.startsWith("http", ignoreCase = true)) url else Constants.NETWORK_DOMAIN + url
    AsyncImage(
        model = ImageRequest.Builder(LocalContext.current)
            .data(imageURL)
            .crossfade(true)
            .build(),
        contentDescription = stringResource(R.string.cart),
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(96.dp)
            .clip(MaterialTheme.shapes.medium)
    )
}

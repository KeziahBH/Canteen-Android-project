package com.example.canteen.fragments.orderfragment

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.canteen.R
import com.example.canteen.models.MessQueueResponse
import com.example.canteen.models.Order
import com.example.canteen.models.OrderDetails
import com.example.canteen.utilities.Constants
import com.example.canteen.viewmodels.OrderViewModel
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterialApi::class)
@Composable
fun OrderDetail(
    orderViewModel: OrderViewModel,
    orderList: List<Order>,
    messQueue: MessQueueResponse? = null,
    currentUserId: String? = null,
    isStaff: Boolean = false,
    onRefresh: () -> Unit = {}
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colorResource(id = R.color.background))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        item(key = "mess_queue_board") {
            MessQueueBoard(
                messQueue = messQueue,
                currentUserId = currentUserId,
                isStaff = isStaff,
                onRefresh = onRefresh,
                onAdvanceStatus = { orderId, nextStatus ->
                    orderViewModel.updateOrderStatus(orderId, nextStatus, currentUserId)
                }
            )
        }

        if (orderList.isNotEmpty()) {
            item(key = "my_orders_header") {
                Text(
                    text = "My Orders (${orderList.size})",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 2.dp)
                )
            }

            items(items = orderList, key = { it.id ?: it.hashCode() }) { order ->
                val dismissState = rememberDismissState()
                if (dismissState.isDismissed(DismissDirection.EndToStart)) {
                    LaunchedEffect(order.id) {
                        orderViewModel.deleteOrder(order)
                    }
                }
                val queuePos = messQueue?.activeQueue?.indexOfFirst { it.id == order.id }?.let { idx ->
                    if (idx >= 0) idx + 1 else null
                }
                ItemCart(
                    modifier = Modifier.animateItemPlacement(),
                    dismissState = dismissState,
                    order = order,
                    queuePosition = queuePos,
                    onCancelOrder = {
                        order.id?.let { id ->
                            orderViewModel.updateOrderStatus(id, 4, currentUserId)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun MessQueueBoard(
    messQueue: MessQueueResponse?,
    currentUserId: String?,
    isStaff: Boolean,
    onRefresh: () -> Unit,
    onAdvanceStatus: (Int, Int) -> Unit
) {
    Card(
        backgroundColor = Color(0xFFEAF3FF),
        shape = RoundedCornerShape(12.dp),
        elevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Live Mess Queue",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = Color(0xFF1A237E)
                )
                IconButton(onClick = onRefresh, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh Queue",
                        tint = Color(0xFF1A237E)
                    )
                }
            }

            if (messQueue == null) {
                Text("Loading queue status...", fontSize = 12.sp, color = Color.Gray)
            } else {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    QueueStatChip("In Queue", messQueue.waitingCount, Color(0xFFFFA000))
                    QueueStatChip("Preparing", messQueue.preparingCount, Color(0xFF1976D2))
                    QueueStatChip("Ready", messQueue.readyCount, Color(0xFF2E7D32))
                    QueueStatChip("Wait", messQueue.estimatedWaitMinutes, Color(0xFF5E35B1), suffix = "m")
                }

                if (messQueue.nowServingTokens.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Ready for Pickup: ${messQueue.nowServingTokens.joinToString(", ")}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color(0xFF1B5E20)
                    )
                }

                if (messQueue.activeQueue.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(messQueue.activeQueue) { qOrder ->
                            val isMine = !currentUserId.isNullOrBlank() && qOrder.userid == currentUserId
                            val token = qOrder.expressid ?: "#${qOrder.id}"
                            val st = qOrder.status ?: 0
                            val (label, bg) = statusStyle(st)
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isMine) Color(0xFF1A237E) else Color.White,
                                elevation = 1.dp
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                    Text(
                                        text = if (isMine) "$token (YOU)" else token,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = if (isMine) Color.White else Color.Black
                                    )
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        color = if (isMine) Color(0xFFFFE082) else bg
                                    )
                                    if (isStaff && qOrder.id != null && st < 3) {
                                        val nextSt = st + 1
                                        val actionLabel = when (st) {
                                            0 -> "Prepare"
                                            1 -> "Ready"
                                            else -> "Complete"
                                        }
                                        TextButton(
                                            onClick = { onAdvanceStatus(qOrder.id, nextSt) },
                                            contentPadding = PaddingValues(0.dp),
                                            modifier = Modifier.height(24.dp)
                                        ) {
                                            Text(
                                                text = actionLabel,
                                                fontSize = 11.sp,
                                                color = if (isMine) Color(0xFF80D8FF) else Color(0xFF1976D2)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Mess Queue is currently empty — no wait!", fontSize = 12.sp, color = Color(0xFF2E7D32))
                }
            }
        }
    }
}

@Composable
private fun QueueStatChip(label: String, count: Int, accent: Color, suffix: String = "") {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color.White,
        elevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "$count$suffix",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = accent
            )
            Text(text = label, fontSize = 10.sp, color = Color.DarkGray)
        }
    }
}

private fun statusStyle(status: Int?): Pair<String, Color> {
    return when (status) {
        0 -> "In Queue" to Color(0xFFEF6C00)
        1 -> "Preparing" to Color(0xFF1565C0)
        2 -> "Ready for Pickup!" to Color(0xFF2E7D32)
        3 -> "Completed" to Color(0xFF546E7A)
        4 -> "Cancelled" to Color(0xFFC62828)
        else -> "In Queue" to Color(0xFFEF6C00)
    }
}

@OptIn(ExperimentalMaterialApi::class)
@Composable
private fun ItemCart(
    order: Order,
    dismissState: DismissState,
    queuePosition: Int?,
    onCancelOrder: () -> Unit,
    modifier: Modifier = Modifier
) {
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
                    .padding(vertical = 4.dp, horizontal = 4.dp)
                    .fillMaxSize()
                    .background(color, shape = RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete Order",
                    modifier = Modifier
                        .scale(scale)
                        .size(28.dp)
                )
            }
        },
        dismissContent = {
            Card(
                backgroundColor = Color.White,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp, horizontal = 4.dp),
                elevation = animateDpAsState(
                    if (dismissState.dismissDirection != null) 4.dp else 1.dp
                ).value
            ) {
                ItemCardContent(order, queuePosition, onCancelOrder)
            }
        }
    )
}

@Composable
fun ItemCardContent(
    order: Order,
    queuePosition: Int? = null,
    onCancelOrder: () -> Unit = {}
) {
    var expanded by remember { mutableStateOf(false) }
    val (statusLabel, statusColor) = statusStyle(order.status)
    val token = order.expressid ?: "MQ-${order.id ?: 0}"

    Column(
        modifier = Modifier
            .padding(start = 10.dp, top = 12.dp, bottom = 12.dp, end = 6.dp)
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 4.dp)
            ) {
                var totalPrice = order.totalAmount ?: 0f
                if (totalPrice == 0f) {
                    order.detailsList?.forEach {
                        totalPrice += it.num * it.price
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Token: $token",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Surface(
                        color = statusColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = statusLabel,
                            color = statusColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                if (queuePosition != null && (order.status ?: 0) < 2) {
                    Text(
                        text = "Queue Position: #$queuePosition",
                        color = Color(0xFF1565C0),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Text(
                    text = "${order.orderType ?: "Mess Queue Pickup"} • Total: ₹${String.format(Locale.US, "%.2f", totalPrice)}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "Note: ${order.address} • Phone: ${order.phone}",
                    fontSize = 12.sp,
                    color = Color.DarkGray
                )
                Text(
                    text = "Ordered: ${order.cdate ?: ""}",
                    fontSize = 11.sp,
                    color = Color.Gray
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                if ((order.status ?: 0) == 0) {
                    TextButton(
                        onClick = onCancelOrder,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text("Cancel", color = Color(0xFFC62828), fontSize = 12.sp)
                    }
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

        if (expanded) {
            Column(
                modifier = Modifier
                    .padding(start = 6.dp, top = 8.dp, bottom = 4.dp, end = 4.dp)
            ) {
                order.detailsList?.forEach { details ->
                    ItemCardContentDetails(details)
                    Spacer(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ItemCardContentDetails(orderDetails: OrderDetails) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colorResource(id = R.color.color_item), shape = RoundedCornerShape(8.dp))
            .padding(8.dp)
    ) {
        GoodsImage(url = orderDetails.goods?.thumbnail ?: "")
        Column(
            modifier = Modifier
                .padding(start = 10.dp, top = 4.dp)
        ) {
            Text(text = orderDetails.goods?.name ?: orderDetails.goodsid, fontWeight = FontWeight.Bold, maxLines = 1)
            GoodsPrice(orderDetails = orderDetails)
        }
    }
}

@Composable
fun GoodsPrice(orderDetails: OrderDetails) {
    val totalPrice = orderDetails.price * orderDetails.num
    Text(
        text = "₹${String.format(Locale.US, "%.2f", orderDetails.price)} × ${orderDetails.num}\nSubtotal: ₹${String.format(Locale.US, "%.2f", totalPrice)}",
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
            .size(80.dp)
            .clip(MaterialTheme.shapes.medium)
    )
}

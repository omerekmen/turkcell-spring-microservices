package com.turkcell.order_service.presentation;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.turkcell.common.api.ApiResult;
import com.turkcell.common.mediator.Mediator;
import com.turkcell.order_service.application.command.PlaceOrderCommand;
import com.turkcell.order_service.application.query.GetOrderQuery;
import com.turkcell.order_service.application.query.ListOrdersQuery;
import com.turkcell.order_service.domain.Order;
import com.turkcell.order_service.presentation.dto.CreateOrderRequest;
import com.turkcell.order_service.presentation.dto.OrderResponse;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final Mediator mediator;

    public OrderController(Mediator mediator) {
        this.mediator = mediator;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResult<OrderResponse> create(@RequestBody CreateOrderRequest request) {
        List<PlaceOrderCommand.Item> items = request.items() == null ? List.of()
                : request.items().stream()
                        .map(i -> new PlaceOrderCommand.Item(i.productId(), i.productName(), i.quantity(), i.unitPrice()))
                        .toList();
        Order order = mediator.send(new PlaceOrderCommand(request.customerId(), items));
        return ApiResult.success(HttpStatus.CREATED.value(), "Order placed", OrderResponse.from(order));
    }

    @GetMapping("/{id}")
    public ApiResult<OrderResponse> get(@PathVariable UUID id) {
        return ApiResult.success("Order retrieved", OrderResponse.from(mediator.query(new GetOrderQuery(id))));
    }

    @GetMapping
    public ApiResult<List<OrderResponse>> list() {
        List<OrderResponse> orders = mediator.query(new ListOrdersQuery()).stream()
                .map(OrderResponse::from).toList();
        return ApiResult.success("Orders retrieved", orders);
    }
}

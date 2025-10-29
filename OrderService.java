package com.example.master_springboot.service;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.RandomUtil;
import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.master_springboot.common.Result;
import com.example.master_springboot.constants.Constants;
import com.example.master_springboot.entity.*;
import com.example.master_springboot.exception.ServiceException;
import com.example.master_springboot.mapper.GoodMapper;
import com.example.master_springboot.mapper.OrderGoodsMapper;
import com.example.master_springboot.mapper.OrderMapper;
import com.example.master_springboot.mapper.StandardMapper;
import com.example.master_springboot.utils.TokenUtils;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.xml.internal.fastinfoset.stax.events.Util;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Map;

@Service
public class OrderService extends ServiceImpl<OrderMapper, Order> {

    @Resource
    private OrderMapper orderMapper;
    @Resource
    private OrderGoodsMapper orderGoodsMapper;
    @Resource
    private StandardMapper standardMapper;
    @Resource
    private GoodMapper goodMapper;
    @Transactional
    public String saveOrder(Order order) {
        Integer goodId = null;
        String goods1 = order.getGoods();
        ObjectMapper objectMapper = new ObjectMapper();
        try {
            // 解析JSON数组
            JsonNode rootNode = objectMapper.readTree(goods1);
            // 获取第一个商品对象
            JsonNode firstGood = rootNode.get(0);
            // 获取商品对象中的id属性
            goodId = Math.toIntExact(firstGood.get("id").asLong());
            // 现在你可以对获取到的goodId进行后续操作，比如输出到日志或者进行其他处理
        } catch (Exception e) {
            e.printStackTrace();
        }
        Good good1 = goodMapper.selectById(goodId);
        order.setGoodsId(good1.getUserId());

        order.setUserId(TokenUtils.getCurrentUser().getId());
        String orderNo = DateUtil.format(new Date(), "yyyyMMddHHmmss") + RandomUtil.randomNumbers(6);
        order.setOrderNo(orderNo);
        order.setCreateTime(DateUtil.now());

        orderMapper.insertOrder(order);
        OrderGoods orderGoods = new OrderGoods();
//        查询订单id
        QueryWrapper<Order> qw = new QueryWrapper<>();
        qw.eq("order_no",orderNo);
        List<Order> orders = orderMapper.selectList(qw);
        orderGoods.setOrderId(orders.get(0).getId());
        //遍历order里携带的goods数组，并用orderItem对象来接收
        String goods = order.getGoods();
        List<OrderItem> orderItems = JSON.parseArray(goods, OrderItem.class);
        for (OrderItem orderItem : orderItems) {
            long good_id = orderItem.getId();
            String standard = orderItem.getStandard();
            int num = orderItem.getNum();
            orderGoods.setGoodId(good_id);
            orderGoods.setCount(num);
            orderGoods.setStandard(standard);
            //插入到order_good表
            orderGoodsMapper.insert(orderGoods);
        }
        System.out.println(goods);
        return orderNo;
    }
    //给订单付款
    @Transactional
    public void payOrder(String orderNo) {
        //更改状态为代付款
        orderMapper.payOrder(orderNo);
        System.out.println(orderNo);
        //给对应规格减库存
        Map<String, Object> orderMap = orderMapper.selectByOrderNo(orderNo);
        System.out.println("----");
        System.out.println(orderMap);
        int count = (int) orderMap.get("count");
        Long goodId = (Long) orderMap.get("goodId");
        String standard = (String) orderMap.get("standard");
        int store = standardMapper.getStore(goodId,standard);
        if(store<count){
            throw new ServiceException(Constants.CODE_500,"库存不足");
        }
        standardMapper.deductStore(goodId, standard,store - count);
        //给对应商品加销量和销售额
        LambdaQueryWrapper<Order> orderLambdaQueryWrapper = new LambdaQueryWrapper<>();
        orderLambdaQueryWrapper.eq(Order::getOrderNo,orderNo);
        Order one = getOne(orderLambdaQueryWrapper);
        BigDecimal totalPrice = one.getTotalPrice();
        goodMapper.saleGood(goodId,count,totalPrice);
    }

    public List<Map<String,Object>> selectByUserId(int userId) {
        return orderMapper.selectByUserId(userId);
    }

    public boolean receiveOrder(String orderNo) {
        return orderMapper.receiveOrder(orderNo);
    }
    public boolean getGoods(String orderNo) {
        return orderMapper.getGoods(orderNo);
    }
    public boolean backOrder(String orderNo) {
        return orderMapper.backOrder(orderNo);
    }

    public Map<String,Object> selectByOrderNo(String orderNo) {
        return orderMapper.selectByOrderNo(orderNo);
    }

    public void delivery(String orderNo) {
        System.out.println("测试发货订单编号"+orderNo);
        LambdaUpdateWrapper<Order> orderLambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        orderLambdaUpdateWrapper.eq(Order::getOrderNo,orderNo)
                .set(Order::getState,"已发货");
        update(orderLambdaUpdateWrapper);
    }

    //商户返回属于自己商品的订单
    public Result ProdOrder(int pageNum, int pageSize, String state, String orderNo, User user){
        IPage<Order> orderPage = new Page<>(pageNum,pageSize);
        LambdaQueryWrapper<Order> orderQueryWrapper = new LambdaQueryWrapper<>();
        orderQueryWrapper.ne(Order::getState,"待付款");
        orderQueryWrapper.eq(Order::getGoodsId,user.getId());
        if(!Util.isEmptyString(state)){
            orderQueryWrapper.eq(Order::getState,state);
        }
        if(!Util.isEmptyString(orderNo)){
            orderQueryWrapper.like(Order::getOrderNo,orderNo);
        }
        orderQueryWrapper.orderByDesc(Order::getCreateTime);
        return Result.success(page(orderPage,orderQueryWrapper));
    }

    //管理员返回属于自己商品的订单
    public Result AdminOrder(int pageNum, int pageSize, String state, String orderNo, User user){
        IPage<Order> orderPage = new Page<>(pageNum,pageSize);
        QueryWrapper<Order> orderQueryWrapper = new QueryWrapper<>();
        orderQueryWrapper.ne("state","待付款");
        if(!Util.isEmptyString(state)){
            orderQueryWrapper.eq("state",state);
        }
        if(!Util.isEmptyString(orderNo)){
            orderQueryWrapper.like("order_no",orderNo);
        }
        orderQueryWrapper.orderByDesc("create_time");
        return Result.success(page(orderPage,orderQueryWrapper));
    }
}

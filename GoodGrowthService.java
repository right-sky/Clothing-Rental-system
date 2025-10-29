package com.example.master_springboot.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.master_springboot.entity.GoodGrowth;
import com.example.master_springboot.entity.User;
import com.example.master_springboot.entity.dto.GrowthDto;
import com.example.master_springboot.mapper.GoodGrowthMapper;
import org.junit.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;


/**
 * (GoodGrowth)表服务接口
 *
 * @author makejava
 * @since 2024-03-23 16:10:04
 */
@Service
public class GoodGrowthService extends ServiceImpl<GoodGrowthMapper, GoodGrowth> {

    @Resource
    private GoodGrowthMapper goodGrowthMapper;


    public void addGrowth(GoodGrowth goodGrowth) {
        goodGrowth.setDate(new Date());
        // 获取待加密的 goodId
        Integer goodId = goodGrowth.getGoodId();
        // 使用MD5算法对 goodId 进行加密
        String encryptedId = encryptWithMD5(goodId.toString());
        // 将加密后的结果赋值给 label 属性
        goodGrowth.setLabel(encryptedId);
        getBaseMapper().insert(goodGrowth);
    }

    public List<GoodGrowth> selectList(Integer goodId) {
        LambdaQueryWrapper<GoodGrowth> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(GoodGrowth::getGoodId,goodId);
        List<GoodGrowth> goodGrowths = getBaseMapper().selectList(queryWrapper);
        System.out.println(goodGrowths);
        return goodGrowths;
    }

    private String encryptWithMD5(String input) {
        try {
            // 获取 MD5 摘要算法实例
            MessageDigest md = MessageDigest.getInstance("MD5");
            // 对输入字符串进行加密，并转换为十六进制字符串
            byte[] digest = md.digest(input.getBytes());
            StringBuilder hexString = new StringBuilder();
            for (byte b : digest) {
                hexString.append(String.format("%02x", b));
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            e.printStackTrace();
            return null;
        }
    }

    public String selectAccessCode(Integer goodId) {
        LambdaQueryWrapper<GoodGrowth> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(GoodGrowth::getGoodId,goodId);
        List<GoodGrowth> goodGrowths = getBaseMapper().selectList(queryWrapper);
        System.out.println(goodGrowths);
        return goodGrowths.get(0).getLabel();
    }

    public User selectGoodUsr(String goodLabel) {
        List<User> users = goodGrowthMapper.selectGoodUsr(goodLabel);
        return users.get(0);
    }

    public List<GoodGrowth> selectGoodAccess(String goodLabel) {
        LambdaQueryWrapper<GoodGrowth> queryWrapper2 = new LambdaQueryWrapper<>();
        queryWrapper2.eq(GoodGrowth::getLabel,goodLabel);
        List<GoodGrowth> goodGrowths = getBaseMapper().selectList(queryWrapper2);
        System.out.println(goodGrowths);
        return goodGrowths;
    }

    public List<GrowthDto> selectHash() {
        LambdaQueryWrapper<GoodGrowth> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.orderByDesc(GoodGrowth::getDate);
        List<GoodGrowth> goodGrowths = goodGrowthMapper.selectList(queryWrapper);



        List<GrowthDto> growthDtos = new ArrayList<>();
        for (int i = 0; i < goodGrowths.size(); i++) {
            GoodGrowth goodGrowth = goodGrowths.get(i);
            GrowthDto growthDto = convertToDto(goodGrowth);
            growthDto.setAa(i + 1);
            growthDtos.add(growthDto);
        }
        return growthDtos;
    }

    private GrowthDto convertToDto(GoodGrowth goodGrowth) {
        GrowthDto growthDto = new GrowthDto();
        // 将 ID 进行 MD5 加密
        String idMd5 = encryptWithMD5(goodGrowth.getId().toString());
        growthDto.setId(idMd5);

        // 继续为 growthDto 设置其他属性，需要从 goodGrowth 中获取相应属性并设置到 growthDto 中
        // 示例：growthDto.setName(goodGrowth.getName());
        // 示例：growthDto.setAge(goodGrowth.getAge());
        return growthDto;
    }

}


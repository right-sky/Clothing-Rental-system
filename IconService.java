package com.example.master_springboot.service;

import com.example.master_springboot.entity.Icon;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.master_springboot.mapper.IconMapper;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

@Service
public class IconService extends ServiceImpl<IconMapper, Icon> {

    @Resource
    private IconMapper iconMapper;

    public List<Icon> getIconCategoryMapList() {
        return iconMapper.getIconCategoryMapList();
    }
}

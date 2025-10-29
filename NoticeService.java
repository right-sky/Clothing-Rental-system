package com.example.master_springboot.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.master_springboot.entity.Notice;
import com.example.master_springboot.mapper.NoticeMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;


/**
 * (Notice)表服务接口
 *
 * @author makejava
 * @since 2024-04-17 17:51:36
 */
@Service
public class NoticeService extends ServiceImpl<NoticeMapper, Notice> {

    @Resource
    private NoticeMapper noticeMapper;



    public IPage<Notice> findFullPage(Integer pageNum, Integer pageSize, String searchText, Integer noticeId) throws JsonProcessingException {
        LambdaQueryWrapper<Notice> query = new LambdaQueryWrapper<>();
        //对名称和描述进行模糊查询
        if (StrUtil.isNotBlank(searchText)) {
            query.like(Notice::getContent, searchText).or().eq(Notice::getId,searchText);
        }
        if(noticeId != null){
            query.eq(Notice::getId,noticeId);
        }
        //筛除掉已被删除的公告
        query.eq(Notice::getIsDelete,0);
        IPage<Notice> page = this.page(new Page<>(pageNum, pageSize), query);
        return page;
    }

    public void addNotice(Notice notice) {
        if (notice.getId() == null){
            notice.setId(0);
            notice.setIsDelete(0);
            // 获取当前时间
            Date currentTime = new Date();
            // 设置当前时间到 notice 对象中的 createTime 属性
            notice.setCreateTime(currentTime);

            getBaseMapper().insert(notice);
        }else {
            // 获取当前时间
            Date currentTime = new Date();
            // 设置当前时间到 notice 对象中的 createTime 属性
            notice.setCreateTime(currentTime);

            getBaseMapper().updateById(notice);
        }

    }

    public void deleteNotice(Integer id) {
        Notice notice = getBaseMapper().selectById(id);
        notice.setIsDelete(1);
        getBaseMapper().updateById(notice);
    }

    public List<Notice> getNoticeList() {


        LambdaQueryWrapper<Notice> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Notice::getIsDelete,0);
        List<Notice> list = list(queryWrapper);
        return noticeMapper.getNoticeList();
    }
}


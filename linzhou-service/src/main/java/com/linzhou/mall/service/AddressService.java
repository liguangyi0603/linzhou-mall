package com.linzhou.mall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.linzhou.mall.common.dto.AddressRequest;
import com.linzhou.mall.common.exception.BusinessException;
import com.linzhou.mall.dao.entity.Address;
import com.linzhou.mall.dao.mapper.AddressMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 收货地址服务
 */
@Service
@RequiredArgsConstructor
public class AddressService {

    private final AddressMapper addressMapper;

    public List<Address> list(Long userId) {
        return addressMapper.selectList(Wrappers.<Address>lambdaQuery()
                .eq(Address::getUserId, userId)
                .orderByDesc(Address::getIsDefault)
                .orderByDesc(Address::getId));
    }

    @Transactional
    public Address save(Long userId, AddressRequest req) {
        Address address = new Address();
        address.setUserId(userId);
        address.setReceiver(req.getReceiver());
        address.setPhone(req.getPhone());
        address.setProvince(req.getProvince());
        address.setCity(req.getCity());
        address.setDistrict(req.getDistrict());
        address.setDetail(req.getDetail());
        address.setIsDefault(req.getIsDefault() == null ? 0 : req.getIsDefault());
        if (address.getIsDefault() == 1) {
            clearDefault(userId);
        }
        addressMapper.insert(address);
        return address;
    }

    @Transactional
    public Address update(Long userId, Long id, AddressRequest req) {
        Address address = addressMapper.selectById(id);
        if (address == null || !address.getUserId().equals(userId)) {
            throw new BusinessException("地址不存在");
        }
        address.setReceiver(req.getReceiver());
        address.setPhone(req.getPhone());
        address.setProvince(req.getProvince());
        address.setCity(req.getCity());
        address.setDistrict(req.getDistrict());
        address.setDetail(req.getDetail());
        address.setIsDefault(req.getIsDefault() == null ? address.getIsDefault() : req.getIsDefault());
        if (address.getIsDefault() == 1) {
            clearDefault(userId);
        }
        addressMapper.updateById(address);
        return address;
    }

    public void delete(Long userId, Long id) {
        addressMapper.delete(Wrappers.<Address>lambdaQuery()
                .eq(Address::getId, id)
                .eq(Address::getUserId, userId));
    }

    private void clearDefault(Long userId) {
        Address patch = new Address();
        patch.setIsDefault(0);
        addressMapper.update(patch, Wrappers.<Address>lambdaUpdate().eq(Address::getUserId, userId));
    }
}
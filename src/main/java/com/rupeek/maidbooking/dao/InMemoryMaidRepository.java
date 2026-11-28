package com.rupeek.maidbooking.dao;

import com.rupeek.maidbooking.domain.model.Maid;
import com.rupeek.maidbooking.exception.MaidAlreadyExistsException;
import org.springframework.stereotype.Repository;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryMaidRepository implements MaidRepository {
    private final Map<String, Maid> maids = new ConcurrentHashMap<>();
    public Maid saveNew(Maid maid) {
        if (maids.putIfAbsent(maid.id(), maid) != null) {
            throw new MaidAlreadyExistsException(maid.id());
        }
        return maid;
    }
    public Maid save(Maid maid) { maids.put(maid.id(), maid); return maid; }
    public Optional<Maid> findById(String id) { return Optional.ofNullable(maids.get(id)); }
    public List<Maid> findAll() { return new ArrayList<>(maids.values()); }
}

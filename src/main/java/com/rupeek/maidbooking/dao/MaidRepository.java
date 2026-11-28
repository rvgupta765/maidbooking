package com.rupeek.maidbooking.dao;

import com.rupeek.maidbooking.domain.model.Maid;
import java.util.*;

public interface MaidRepository {
    Maid saveNew(Maid maid);
    Maid save(Maid maid);
    Optional<Maid> findById(String id);
    List<Maid> findAll();
}

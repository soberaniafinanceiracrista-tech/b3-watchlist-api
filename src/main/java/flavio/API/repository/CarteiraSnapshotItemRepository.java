package flavio.API.repository;

import flavio.API.model.CarteiraSnapshotItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CarteiraSnapshotItemRepository extends JpaRepository<CarteiraSnapshotItem, Long> {

    void deleteBySnapshotId(UUID snapshotId);

    List<CarteiraSnapshotItem> findBySnapshotIdOrderByTickerAsc(UUID snapshotId);
}

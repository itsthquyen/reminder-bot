package vn.botnhacviec.team.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.team.domain.ShareLink;

public interface ShareLinkRepository extends JpaRepository<ShareLink, String> {
}

package vn.botnhacviec.user.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.domain.ChannelAccount;

import java.util.List;
import java.util.Optional;

public interface ChannelAccountRepository extends JpaRepository<ChannelAccount, Long> {

    Optional<ChannelAccount> findByChannelAndExternalUserId(Channel channel, String externalUserId);

    /** Tài khoản của người dùng, tài khoản chính đứng đầu. */
    List<ChannelAccount> findByUserIdOrderByPrimaryDescIdAsc(Long userId);

    Optional<ChannelAccount> findFirstByChannelAndUsernameIgnoreCase(Channel channel, String username);

    Optional<ChannelAccount> findFirstByUserIdAndChannel(Long userId, Channel channel);
}

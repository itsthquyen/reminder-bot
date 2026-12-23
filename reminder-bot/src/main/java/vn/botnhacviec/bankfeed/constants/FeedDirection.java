package vn.botnhacviec.bankfeed.constants;

/** Chiều tiền muốn được báo. */
public enum FeedDirection {
    ALL, OUT, IN;

    public boolean wants(boolean outgoing) {
        return this == ALL || outgoing == (this == OUT);
    }
}

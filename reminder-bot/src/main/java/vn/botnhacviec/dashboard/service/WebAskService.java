package vn.botnhacviec.dashboard.service;

import vn.botnhacviec.dashboard.dto.AskResultDto;

/** Ô hỏi trợ lý trên trang web. */
public interface WebAskService {

    AskResultDto ask(long uid, String question,String session);
}

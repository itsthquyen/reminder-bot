package vn.botnhacviec.phraseguess.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.service.AbsorbGuardService;
import vn.botnhacviec.phraseguess.constants.PhraseGuessConstants;
import vn.botnhacviec.phraseguess.constants.PhraseGuessPatterns;
import vn.botnhacviec.phraseguess.service.FeatureGuesserService;

@Service
public class AbsorbGuardServiceImpl implements AbsorbGuardService {

    private final FeatureGuesserService guesser;

    public AbsorbGuardServiceImpl(FeatureGuesserService guesser) {
        this.guesser = guesser;
    }

    @Override
    public boolean isOrder(FeatureKind kind, String text) {
        var ranked = guesser.guess(kind.key(), text);
        if (ranked.isEmpty()) return false;
        var top = ranked.getFirst();
        return top.sure() >= PhraseGuessConstants.LIKELY && !PhraseGuessPatterns.CONTENT_ACTION.matcher(top.key()).matches();
    }
}

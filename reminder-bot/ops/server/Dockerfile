# Đóng gói trên máy chủ từ app.jar đã build sẵn. Dùng bởi ops/deploy.sh.
# Có ảnh nền bot-co-media (Dockerfile.media) thì bot nghe được tin thoại và đọc được hóa đơn.
ARG BASE=eclipse-temurin:25-jre
FROM ${BASE}
WORKDIR /app
RUN (id app >/dev/null 2>&1 || useradd --system --create-home app) && mkdir -p /app/data && chown -R app:app /app
USER app
COPY --chown=app:app app.jar /tmp/bot.jar
# Tách jar rồi chạy thử một lần với database trong bộ nhớ để ghi lại các lớp đã nạp.
# Lần chạy thật đọc bản ghi này nên khởi động nhanh hơn. Ghi hỏng thì bỏ qua, bot vẫn chạy như thường.
RUN java -Djarmode=tools -jar /tmp/bot.jar extract --destination /app/bot && rm /tmp/bot.jar \
 && cd /app/bot && (mv *.jar app.jar 2>/dev/null || true) \
 && if [ -d /opt/media-runtime ]; then ln -s /opt/media-runtime media-runtime; fi \
 && (java -Xmx450m -XX:AOTCacheOutput=app.aot -Dspring.context.exit=onRefresh -Duser.timezone=UTC \
      "-Dspring.datasource.url=jdbc:h2:mem:aot;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH" \
      -Dspring.datasource.username=sa -Dspring.datasource.password= -Dapp.telegram.enabled=false -Dapp.zalo.enabled=false \
      -Dapp.scheduler.enabled=false -Dapp.notes.data-dir=/tmp/aot-data -jar app.jar > /tmp/aot.log 2>&1 \
    || (echo "Khong tao duoc AOT cache, bo qua"; rm -f app.aot; tail -5 /tmp/aot.log)); rm -rf /tmp/aot-data
ENV JAVA_OPTS="-XX:MaxRAMPercentage=65 -Duser.timezone=UTC"
ENTRYPOINT ["sh","-c","cd /app/bot && exec java $([ -f app.aot ] && echo -XX:AOTCache=app.aot) $JAVA_OPTS -jar app.jar"]

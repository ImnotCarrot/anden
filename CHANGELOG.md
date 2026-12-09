# Changelog

## [0.2.0](https://github.com/ImnotCarrot/anden/compare/v0.1.0...v0.2.0) (2026-12-09)


### Features

* **alerts:** resolve Renfe notices against the schedule ([940fdc5](https://github.com/ImnotCarrot/anden/commit/940fdc5d491006ec9090c33744ff21b3f1521d5f))
* **api:** expose a trip's stops and a stop's departures board ([b127f33](https://github.com/ImnotCarrot/anden/commit/b127f33c3ec9774fae341a782c8d7e8c10929db3))
* **api:** expose active alerts by núcleo, stop and route ([2aaa150](https://github.com/ImnotCarrot/anden/commit/2aaa1504003e3c7a0d1be2857d46e0af92ecbe0d))
* **api:** stream live trains over Server-Sent Events ([5cfad30](https://github.com/ImnotCarrot/anden/commit/5cfad30f4125cef375e43734fa819a4e008df878))
* **gtfs:** count failed schedule refreshes ([e1663b3](https://github.com/ImnotCarrot/anden/commit/e1663b3f38c3013574b84990f963427eac20e303))
* **gtfs:** list the routes calling at a stop ([6455c1b](https://github.com/ImnotCarrot/anden/commit/6455c1b9af29d39fa3dfe6724b8db3e063aa7fc9))
* **gtfs:** look up the schedule context of live trains ([2e8c605](https://github.com/ImnotCarrot/anden/commit/2e8c6052547821d2120117db5f49a6b55de0e1fb))
* **gtfs:** query a trip's stops and a stop's departures ([12a428b](https://github.com/ImnotCarrot/anden/commit/12a428bcf4238f4909178b212a03e5892499a229))
* **live:** combine trips and departures with realtime delays ([a13e732](https://github.com/ImnotCarrot/anden/commit/a13e732cf72b55b84df87cbc9f46f9e3dc164e21))
* **live:** join realtime positions with the schedule ([8d3f31b](https://github.com/ImnotCarrot/anden/commit/8d3f31bb130489f5b212fbda2e690f8ba7dcb5f1))
* **realtime:** expose read counts and feed gauges as metrics ([1012a4f](https://github.com/ImnotCarrot/anden/commit/1012a4f1bc3c7bc93a9919a03535d7b11a6a6902))
* **realtime:** fetch feeds with conditional requests ([062f673](https://github.com/ImnotCarrot/anden/commit/062f67327f938509ade0000b24ebcafdf220e269))
* **realtime:** map GTFS-RT messages to immutable records ([f273e2b](https://github.com/ImnotCarrot/anden/commit/f273e2b868d5a5d1cf09acda610bec695246f28c))
* **realtime:** poll the feeds every 30 s with per-feed backoff ([607f469](https://github.com/ImnotCarrot/anden/commit/607f469af2fa4c3ffb00b3972632f63e3ce93fc4))
* **realtime:** report a degraded health when feed data goes stale ([4cfc80e](https://github.com/ImnotCarrot/anden/commit/4cfc80e46179aa9d5ca4e54155804c41028cb8da))


### Refactoring

* **api:** share núcleo validation across controllers ([3db64fe](https://github.com/ImnotCarrot/anden/commit/3db64fe1f642b5c70886aea0cd3d89aa3eaebd96))
* **api:** share the line representation ([5c31807](https://github.com/ImnotCarrot/anden/commit/5c31807e10afb3db71e424f7484dcc058941425f))


### Documentation

* record how alerts are merged, resolved and filtered ([d3c37b0](https://github.com/ImnotCarrot/anden/commit/d3c37b004ce9e58f8bdf00f99be2e41179a87bf8))
* record how delays apply to stops and departures ([5caae13](https://github.com/ImnotCarrot/anden/commit/5caae13bfd50958eb8061b2631d0824fbaf4a6bb))
* record the feed health and metrics design ([f9c62ec](https://github.com/ImnotCarrot/anden/commit/f9c62ec4da40b1d6218b34549b88f73de343558e))
* record the live stream design ([74a453e](https://github.com/ImnotCarrot/anden/commit/74a453e734a14583296037990287e2e74ffe2384))
* record the realtime reader decision and feed findings ([e0679d0](https://github.com/ImnotCarrot/anden/commit/e0679d0d93caf94eef7997e12b4cc47c8c826049))

## 0.1.0 (2026-12-09)


### Features

* **api:** expose núcleos, routes and stops with OpenAPI docs ([ff1d927](https://github.com/ImnotCarrot/anden/commit/ff1d9276391725177ffe032b6e8b2a645c865413)), closes [#15](https://github.com/ImnotCarrot/anden/issues/15)
* **backend:** configure datasource, virtual threads and Madrid clock ([20c2c4f](https://github.com/ImnotCarrot/anden/commit/20c2c4fdca803d7dffebba985cfcb62005f69c1c))
* **gtfs:** add schema for the schedule window ([0215297](https://github.com/ImnotCarrot/anden/commit/021529759dbe3a4cd01ffb1a2886e64d5eaded16))
* **gtfs:** download the feed with conditional requests ([bea6865](https://github.com/ImnotCarrot/anden/commit/bea6865ff47f0d834f31a41224a61a06f91b564c))
* **gtfs:** import the schedule window daily via COPY and a swap ([c7aa72c](https://github.com/ImnotCarrot/anden/commit/c7aa72ca4ca7288baa606cc9f3cb4f2fe3945035)), closes [#3](https://github.com/ImnotCarrot/anden/issues/3)
* **gtfs:** model GTFS times, the schedule window and Renfe names ([42f91bf](https://github.com/ImnotCarrot/anden/commit/42f91bfe0db2066fcad9d1b6aa51949ad979847b))
* **gtfs:** query núcleos, routes and served stops ([82035f8](https://github.com/ImnotCarrot/anden/commit/82035f85850a6b0a4f12552828e7b1dd6e3f3cc9))


### Bug Fixes

* **backend:** make the Maven wrapper executable ([b068ef4](https://github.com/ImnotCarrot/anden/commit/b068ef49b95cbdbc3ea95dc7846e3205cf5876d4))


### Documentation

* accept workflow decisions and record stack and storage choices ([b369130](https://github.com/ImnotCarrot/anden/commit/b36913077c8fc9a4ffb131801b48f5708011c400))
* add decision log with git workflow and project shortlist ([46dc2fd](https://github.com/ImnotCarrot/anden/commit/46dc2fd9871a2f221a31ba19bbe4ddb785453bda))
* add readme, architecture overview and data source notes ([65e795e](https://github.com/ImnotCarrot/anden/commit/65e795ebf300ee06f6545f44312890a0eadc9a83))
* **data:** confirm the núcleo mapping and record import findings ([6ed4c22](https://github.com/ImnotCarrot/anden/commit/6ed4c224d57cd210af6c20a600fc3e4d4b6633fa))
* **data:** record Renfe Data license and attribution obligations ([53112fd](https://github.com/ImnotCarrot/anden/commit/53112fd64942da0e3d192f81e88ffc3c3786235e)), closes [#14](https://github.com/ImnotCarrot/anden/issues/14)
* record Spring Boot 4.2 and Spring JDBC decisions ([d04bc62](https://github.com/ImnotCarrot/anden/commit/d04bc62dddafa5b4d8d38fc141a831f3acbef454))

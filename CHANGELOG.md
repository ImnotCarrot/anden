# Changelog

## [1.0.1](https://github.com/ImnotCarrot/anden/compare/v1.0.0...v1.0.1) (2026-12-10)


### Performance

* **backend:** start the heap at 64 MB instead of a share of the RAM ([eb3ddc9](https://github.com/ImnotCarrot/anden/commit/eb3ddc95465c8007fa2042ab63dde9fd0540715d))
* **backend:** trim the JVM's native memory and cap it at two cores ([0e05e5c](https://github.com/ImnotCarrot/anden/commit/0e05e5cd6129fc4994f06755b227851920cc80e7))
* **frontend:** close the live stream while the page is hidden ([f344a9e](https://github.com/ImnotCarrot/anden/commit/f344a9e7c4eaf5719d6c3eac814fed84324a35e4))
* **infra:** check the containers' health every minute once started ([5fc25a4](https://github.com/ImnotCarrot/anden/commit/5fc25a4f48e131c9763e12faccbbb04e23c0f491))


### Refactoring

* tidy up the code ([3277161](https://github.com/ImnotCarrot/anden/commit/3277161f7422556b706ef8168b306a7ba9851b4a))


### Documentation

* record how anden starts with the PC and what it uses ([1a62a1e](https://github.com/ImnotCarrot/anden/commit/1a62a1e2ae294609675d91e71d2617d1ae6db3e8))
* record the architecture rules ([df87535](https://github.com/ImnotCarrot/anden/commit/df87535efde8f0c8f724d7198720d1e5e0ae632a))

## [1.0.0](https://github.com/ImnotCarrot/anden/compare/v0.2.0...v1.0.0) (2026-12-10)


### Features

* **api:** serve line shapes as GeoJSON ([6d18f83](https://github.com/ImnotCarrot/anden/commit/6d18f835341b8d8916d64624d5a5e673d115278f))
* **api:** serve the punctuality of a núcleo over a range of days ([066dcb7](https://github.com/ImnotCarrot/anden/commit/066dcb788fd13fdd3f51f72cef2f1e1fa864ce63))
* **backend:** optionally start the clock at a given time ([cf171df](https://github.com/ImnotCarrot/anden/commit/cf171df297bf16ecaa23db9f54f946768744da35))
* **frontend:** add the punctuality page ([2c815eb](https://github.com/ImnotCarrot/anden/commit/2c815eb49e95cd25bad7bd117bc62bd7fdb74f36)), closes [#18](https://github.com/ImnotCarrot/anden/issues/18)
* **frontend:** add the React app shell with routing and the API client ([b242cb7](https://github.com/ImnotCarrot/anden/commit/b242cb733a439038959c249afdce3c755c7a9312))
* **frontend:** add the station board and the alerts page ([384eb4c](https://github.com/ImnotCarrot/anden/commit/384eb4ca16909ac8fd798be16493204f4a75866f))
* **frontend:** draw the line tracks under the trains ([371058d](https://github.com/ImnotCarrot/anden/commit/371058dbc7e18f62034623766e4452bd810634e9))
* **frontend:** serve the web from a Caddy image ([4395ccb](https://github.com/ImnotCarrot/anden/commit/4395ccbc2109b4e7027f06bc6813f05377312d33))
* **frontend:** show the live trains of a núcleo on a map ([e294bd8](https://github.com/ImnotCarrot/anden/commit/e294bd88c9444fd6672af31d48bcddbbe3bdee18))
* **gtfs:** import the shapes of the window's trips, thinned to 10 m ([68c5ea7](https://github.com/ImnotCarrot/anden/commit/68c5ea7a4ca8f5e0dd2d549c68544daa270d859e))
* **infra:** add the production compose with its own updater ([9d4fdbe](https://github.com/ImnotCarrot/anden/commit/9d4fdbe4a82c8869ab9f0a1649105a62e210f017)), closes [#13](https://github.com/ImnotCarrot/anden/issues/13)
* **infra:** run everything with a single docker compose up ([6d80b2c](https://github.com/ImnotCarrot/anden/commit/6d80b2cedd78a0fbee8ffec5bf63037f29e2bc25))
* **live:** give live trains their service date and stop sequence ([c59b7b2](https://github.com/ImnotCarrot/anden/commit/c59b7b211852ec431b8e60c96bd5395edb6aa8e9))
* **punctuality:** aggregate each day and drop old detail ([9454270](https://github.com/ImnotCarrot/anden/commit/9454270a13cee093441ef8f5bc8a444010bbabe2)), closes [#11](https://github.com/ImnotCarrot/anden/issues/11)
* **punctuality:** read the aggregates of a range of days ([9c87c39](https://github.com/ImnotCarrot/anden/commit/9c87c39b2b8d20e2b52b4dd5bbaf25e8504f7833))
* **punctuality:** record the delay of every train at every stop ([21d5426](https://github.com/ImnotCarrot/anden/commit/21d5426370639949726b647afd8de5fb7234a711)), closes [#10](https://github.com/ImnotCarrot/anden/issues/10)
* **web:** give every page a new look ([b2347e2](https://github.com/ImnotCarrot/anden/commit/b2347e210e8d4a08f2b9cc09a4ff1d107676c41d))
* **web:** glide the trains to their new position ([9f766bc](https://github.com/ImnotCarrot/anden/commit/9f766bc1641a8ae4811337a0788882492992de1b))
* **web:** redesign the live map and keep its zoom ([12be4d4](https://github.com/ImnotCarrot/anden/commit/12be4d47a29b677be0c3915ed0ec309e92832ba6)), closes [#51](https://github.com/ImnotCarrot/anden/issues/51)


### Bug Fixes

* **frontend:** say the train has left the stop ([518fad6](https://github.com/ImnotCarrot/anden/commit/518fad68c0f093ed4739b664bf7fcd0c6d393244))
* **realtime:** read Renfe's IN_TRANSIT_TO as departed from the stop ([fe66db9](https://github.com/ImnotCarrot/anden/commit/fe66db9f02b22fefe2dab35d0f0b6e946cf28a5a)), closes [#42](https://github.com/ImnotCarrot/anden/issues/42)


### Documentation

* deploy on my PC behind Tailscale Funnel ([7e3c60c](https://github.com/ImnotCarrot/anden/commit/7e3c60ceb21ba1799d9812615a40a991c9b57367)), closes [#12](https://github.com/ImnotCarrot/anden/issues/12)
* finish the README with the demo and screenshots ([9c0b2e9](https://github.com/ImnotCarrot/anden/commit/9c0b2e9b075135672c45dcd4fe31c9f62ace745a)), closes [#19](https://github.com/ImnotCarrot/anden/issues/19)
* record how anden is built and deployed ([7b021d0](https://github.com/ImnotCarrot/anden/commit/7b021d0267652aa8e41e855a89a3038e679045cd))
* record how line shapes are imported and served ([ec2b8af](https://github.com/ImnotCarrot/anden/commit/ec2b8af358f3adf10356b2b7920751f558fdbc66))
* record how punctuality is aggregated ([9362cef](https://github.com/ImnotCarrot/anden/commit/9362cef5fc4c69a9a4af8457202f913371a59e7c))
* record how punctuality is served and shown ([1d24dae](https://github.com/ImnotCarrot/anden/commit/1d24dae9d1b2a0cc53126acdaa26d9192ed733bf))
* record how punctuality observations are kept ([2a16ee1](https://github.com/ImnotCarrot/anden/commit/2a16ee1397e1b7dc30a66aaab9f2aee78392ff6d))
* record how the E2E tests replay the feeds ([bcfc3fe](https://github.com/ImnotCarrot/anden/commit/bcfc3fe68e921e4168bc4ed79961d4fd777edf7a))
* record how the station board and alerts are shown ([b49b396](https://github.com/ImnotCarrot/anden/commit/b49b396156d60a00a57527f9d483a715c9f7fbba))
* record the frontend tooling choices ([f983f1b](https://github.com/ImnotCarrot/anden/commit/f983f1bbbf6a5d98aebae534d6798798615c4b66))
* record the live map design and its tile source ([66d39fb](https://github.com/ImnotCarrot/anden/commit/66d39fbd9b1bab3e41872025a2d4d09e8055c2dd))
* record the map and web redesign ([beed993](https://github.com/ImnotCarrot/anden/commit/beed99382356b031dcdd84e17246febd14ed1809))
* record what Renfe's vehicle statuses mean ([8796c40](https://github.com/ImnotCarrot/anden/commit/8796c401ee70d9a8ad4a4b0500c5fd4568aab289))
* rule out AWS Amplify for hosting ([f96f678](https://github.com/ImnotCarrot/anden/commit/f96f678c9d74c3ee5a0f0851ba039936ed596e02))
* trim the decision log to technical decisions ([c94b620](https://github.com/ImnotCarrot/anden/commit/c94b6204c45cf8724c054df5e607f9f12cf06fb2))
* write the decisions and notes in first person ([76bc4c6](https://github.com/ImnotCarrot/anden/commit/76bc4c60bdd230bdc95f489911cab3804e13f391))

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

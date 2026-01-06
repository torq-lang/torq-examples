/*
 * Copyright (c) 2024-2026 Torqware LLC. All rights reserved.
 *
 * You should have received a copy of the Torq Lang License v1.0 along with this program.
 * If not, see <http://torq-lang.github.io/licensing/torq-lang-license-v1_0>.
 */

package org.torqlang.examples;

import org.torqlang.klvm.*;
import org.torqlang.lang.ArrayType;
import org.torqlang.lang.RecType;
import org.torqlang.lang.Type;
import org.torqlang.lang.TypeCtor;
import org.torqlang.local.*;

import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;

public final class NorthwindDbMod implements KernelModule {

    public static final Str NORTHWIND_DB_STR = Str.of("NorthwindDb");
    public static final Ident NORTHWIND_DB_IDENT = Ident.create(NORTHWIND_DB_STR.value);

    private static final Str CRITERIA_STR = Str.of("criteria");
    private static final Str ENTITY_STR = Str.of("entity");
    private static final Str FIND_ALL_STR = Str.of("findAll");
    private static final Str FIND_BY_KEY_STR = Str.of("findByKey");
    private static final Str KEY_STR = Str.of("key");

    private static final int CONCURRENCY = 4;

    private static final int NORTHWIND_DB_CTOR_ARG_COUNT = 1;

    private final Executor northwindDbExecutor;
    private final NorthwindDb northwindDb;

    private final CompleteRec namesake;
    private final CompleteRec exports;

    private NorthwindDbMod() {
        northwindDbExecutor = new AffinityExecutor("NorthwindDb", CONCURRENCY);
        ActorSystem northwindDbSystem = ActorSystem.builder()
            .setName("NorthwindDb")
            .setExecutor(northwindDbExecutor)
            .build();
        northwindDb = new NorthwindDb(Address.create("northwind_db"),
            northwindDbSystem, CONCURRENCY, 0);
        namesake = Rec.completeRecBuilder()
            .addField(CommonFeatures.$NEW, (CompleteProc) NorthwindDbMod::clsNew)
            .build();
        exports = Rec.completeRecBuilder()
            .addField(NORTHWIND_DB_STR, namesake)
            .build();
    }

    public static NorthwindDbMod singleton() {
        return LazySingleton.SINGLETON;
    }

    private static void clsNew(List<CompleteOrIdent> ys, Env env, Machine machine) throws WaitException {
        if (ys.size() != NORTHWIND_DB_CTOR_ARG_COUNT) {
            throw new InvalidArgCountError(NORTHWIND_DB_CTOR_ARG_COUNT, ys, "NorthwindDb.new");
        }
        NorthwindDbCfg config = new NorthwindDbCfg();
        ys.get(0).resolveValueOrVar(env).bindToValue(config, null);
    }

    public final NorthwindDb northwindDb() {
        return northwindDb;
    }

    public final Executor northwindDbExecutor() {
        return northwindDbExecutor;
    }

    @Override
    public final CompleteRec exports() {
        return exports;
    }

    @Override
    public final CompleteRec namesake() {
        return namesake;
    }

    @Override
    public final Ident namesakeIdent() {
        return NORTHWIND_DB_IDENT;
    }

    private static final class LazySingleton {
        private static final NorthwindDbMod SINGLETON = new NorthwindDbMod();
    }

    @SuppressWarnings("ClassCanBeRecord")
    private static final class NorthwindDbAdapterId {
        final Object originalMessage;
        final ActorRef originalRequester;
        final Object originalRequestId;

        NorthwindDbAdapterId(Object originalMessage, ActorRef originalRequester, Object originalRequestId) {
            this.originalMessage = originalMessage;
            this.originalRequester = originalRequester;
            this.originalRequestId = originalRequestId;
        }
    }

    /*
     * Using an ActorRef as a protocol adapter is a repeating pattern. Note that the adaptation is performed in the
     * caller thread. In the case below, the Torq actor converts requests and the Java actor converts responses.
     */
    @SuppressWarnings("ClassCanBeRecord")
    private static final class NorthwindDbAdapter implements ActorRef {

        private final Address address;

        NorthwindDbAdapter(Address address) {
            this.address = address;
        }

        @Override
        public Address address() {
            return address;
        }

        @SuppressWarnings("unchecked")
        @Override
        public void send(Envelope envelope) {
            if (envelope.isRequest()) {
                CompleteRec message = (CompleteRec) envelope.message();
                if (message.label().equals(FIND_ALL_STR)) {
                    Str entity = (Str) message.findValue(ENTITY_STR);
                    CompleteRec criteria = (CompleteRec) message.findValue(CRITERIA_STR);
                    Map<String, Object> criteriaValue = null;
                    if (criteria.fieldCount() > 0) {
                        criteriaValue = (Map<String, Object>) ValueTools.toNativeValue(criteria);
                    }
                    NorthwindDb.FindAll findAll = new NorthwindDb.FindAll(entity.value, criteriaValue);
                    singleton().northwindDb().send(Envelope.createRequest(findAll,
                        this, new NorthwindDbAdapterId(message, envelope.requester(), envelope.requestId())));
                } else if (message.label().equals(FIND_BY_KEY_STR)) {
                    Str entity = (Str) message.findValue(ENTITY_STR);
                    CompleteRec key = (CompleteRec) message.findValue(KEY_STR);
                    NorthwindDb.FindByKey findByKey = new NorthwindDb.FindByKey(entity.value,
                        (Map<String, Object>) ValueTools.toNativeValue(key));
                    singleton().northwindDb().send(Envelope.createRequest(findByKey,
                        this, new NorthwindDbAdapterId(message, envelope.requester(), envelope.requestId())));
                } else {
                    throw new IllegalArgumentException("Invalid request:" + envelope);
                }
            } else if (envelope.isResponse()) {
                NorthwindDbAdapterId id = (NorthwindDbAdapterId) envelope.requestId();
                CompleteRec originalMessage = (CompleteRec) id.originalMessage;
                Str entity = (Str) originalMessage.findValue(ENTITY_STR);
                String entityName = entity.value;
                RecType entityType = NorthwindTypes.NORTHWIND_TYPES_BY_COLL_NAME.get(entityName);
                Complete responseMessage;
                if (originalMessage.label().equals(FIND_ALL_STR)) {
                    Type arrayType;
                    if (entityType != null) {
                        arrayType = TypeCtor.arrayOf(entityType);
                    } else {
                        arrayType = ArrayType.SINGLETON;
                    }
                    responseMessage = ValueTools.toKernelValue(envelope.message(), arrayType);
                } else if (originalMessage.label().equals(FIND_BY_KEY_STR)) {
                    responseMessage = ValueTools.toKernelValue(envelope.message(), entityType);
                } else {
                    throw new IllegalArgumentException("Invalid response:" + envelope);
                }
                id.originalRequester.send(Envelope.createResponse(responseMessage, id.originalRequestId));
            } else {
                throw new IllegalArgumentException("Not a request or response:" + envelope);
            }
        }
    }

    private static final class NorthwindDbCfg extends OpaqueValue implements NativeActorCfg {

        NorthwindDbCfg() {
        }

        @Override
        public final ActorRef spawn(Address address, ActorSystem system) {
            return new NorthwindDbAdapter(address);
        }
    }
}

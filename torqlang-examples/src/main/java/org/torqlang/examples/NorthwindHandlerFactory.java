/*
 * Copyright (c) 2024 Torqware LLC. All rights reserved.
 *
 * You should have received a copy of the Torq Lang License v1.0 along with this program.
 * If not, see <http://torq-lang.github.io/licensing/torq-lang-license-v1_0>.
 */

package org.torqlang.examples;

import org.eclipse.jetty.server.Handler;
import org.eclipse.jetty.server.Request;
import org.torqlang.klvm.CompleteRec;
import org.torqlang.klvm.Rec;
import org.torqlang.lang.Int64Type;
import org.torqlang.lang.RecType;
import org.torqlang.lang.StrType;
import org.torqlang.lang.TupleTypeExpr;
import org.torqlang.local.*;
import org.torqlang.server.*;
import org.torqlang.util.*;

import java.util.List;

import static org.torqlang.examples.NorthwindLibraryBroker.EXAMPLES_TORQSRC_ROOT;
import static org.torqlang.examples.NorthwindLibraryBroker.NORTHWIND;

/*
 * TODO:
 *     -- add meta tags that define or refer to rate limiters
 *     -- create a rate limiter pool by name, attach rate limiters to api routes
 */
public final class NorthwindHandlerFactory {

    private static TorqCompilerBundled compileWorkspace() throws Exception {
        try {
            return TorqCompiler.create()
                .setLoggingLevel(MessageType.TRACE)
                .setWorkspace(List.of(StandardLibraryBroker.get(), NorthwindLibraryBroker.modulesBroker()))
                .parse()
                .collect()
                .generate()
                .bundle();
        } catch (TorqCompilerError error) {
            for (Message m : error.details()) {
                System.out.println(m.message());
            }
            throw error;
        }
    }

    public static Handler createApiHandler() throws Exception {
        if (true) {
            return createApiHandlerAutomatic();
        } else {
            return createApiHandlerManual();
        }
    }

    private static Handler createApiHandlerAutomatic() throws Exception {
        TorqCompilerBundled bundled = compileWorkspace();
        for (Message m : bundled.messages()) {
            System.out.println(m.message());
        }
        StaticApiRouterBuilder routerBuilder = ApiRouter.staticBuilder();
        for (CompiledApiHandler handler : bundled.apiHandlers().values()) {
            for (CompiledApiRoute route : handler.routes()) {
                routerBuilder.addRoute(
                    route.pathExpr(),
                    handler.actorImage(),
                    ApiDesc.builder()
                        .setContextProvider(NorthwindHandlerFactory::emptyContextProvider)
                        .setPathType(route.pathType())
                        .setQueryType(route.queryType())
                        .setInputType(route.inputType())
                        .setOutputType(route.outputType())
                        .build(),
                    null
                );
            }
        }
        return ApiHandler.builder()
            .setRouter(routerBuilder.build())
            .build();
    }

    private static Handler createApiHandlerManual() throws Exception {

        SourceFileBroker sourceBroker = NorthwindLibraryBroker.actorsBroker();

        // ------------
        // Actor System
        // ------------

        CompleteRec examplesMod = Rec.completeRecBuilder()
            .addField(NorthwindDbMod.NORTHWIND_DB_STR, NorthwindDbMod.singleton().namesake())
            .build();

        ActorSystem system = ActorSystem.builder()
            .addDefaultPackages()
            .addPackage("northwind", examplesMod)
            .build();

        // ---------
        // Customers
        // ---------

        ApiDesc customerApiDesc = ApiDesc.builder()
            .setPathType(TupleTypeExpr.createWithValues(List.of(StrType.SINGLETON, Int64Type.SINGLETON)))
            .setContextProvider(NorthwindHandlerFactory::emptyContextProvider)
            .build();
        ApiDesc customersApiDesc = ApiDesc.builder()
            .setPathType(TupleTypeExpr.createWithValues(List.of(StrType.SINGLETON)))
            .setQueryType(RecType.SINGLETON)
            .setContextProvider(NorthwindHandlerFactory::emptyContextProvider)
            .build();
        SourceString customersHandlerSource = sourceBroker.source(
            SourceFileBroker.append(SourceFileBroker.append(EXAMPLES_TORQSRC_ROOT, NORTHWIND), new FileName(FileType.SOURCE, "CustomersHandler.torq"))
        );
        ActorImage customersHandlerImage = Actor.builder()
            .setSystem(system)
            .actorImage(customersHandlerSource.content());

        // ---------
        // Employees
        // ---------

        ApiDesc employeeApiDesc = ApiDesc.builder()
            .setPathType(TupleTypeExpr.createWithValues(List.of(StrType.SINGLETON, Int64Type.SINGLETON)))
            .setContextProvider(NorthwindHandlerFactory::emptyContextProvider)
            .build();
        ApiDesc employeesApiDesc = ApiDesc.builder()
            .setPathType(TupleTypeExpr.createWithValues(List.of(StrType.SINGLETON)))
            .setQueryType(RecType.SINGLETON)
            .setContextProvider(NorthwindHandlerFactory::emptyContextProvider)
            .build();
        SourceString employeesHandlerSource = sourceBroker.source(
            SourceFileBroker.append(SourceFileBroker.append(EXAMPLES_TORQSRC_ROOT, NORTHWIND), new FileName(FileType.SOURCE, "EmployeesHandler.torq"))
        );
        ActorImage employeesHandlerImage = Actor.builder()
            .setSystem(system)
            .actorImage(employeesHandlerSource.content());

        // ------
        // Orders
        // ------

        ApiDesc orderApiDesc = ApiDesc.builder()
            .setPathType(TupleTypeExpr.createWithValues(List.of(StrType.SINGLETON, Int64Type.SINGLETON)))
            .setContextProvider(NorthwindHandlerFactory::emptyContextProvider)
            .build();
        ApiDesc ordersApiDesc = ApiDesc.builder()
            .setPathType(TupleTypeExpr.createWithValues(List.of(StrType.SINGLETON)))
            .setQueryType(RecType.SINGLETON)
            .setContextProvider(NorthwindHandlerFactory::emptyContextProvider)
            .build();
        ApiDesc orderDetailsApiDesc = ApiDesc.builder()
            .setPathType(TupleTypeExpr.createWithValues(List.of(StrType.SINGLETON, Int64Type.SINGLETON, StrType.SINGLETON)))
            .setQueryType(RecType.SINGLETON)
            .setContextProvider(NorthwindHandlerFactory::emptyContextProvider)
            .build();
        SourceString ordersHandlerSource = sourceBroker.source(
            SourceFileBroker.append(SourceFileBroker.append(EXAMPLES_TORQSRC_ROOT, NORTHWIND), new FileName(FileType.SOURCE, "OrdersHandler.torq"))
        );
        ActorImage ordersHandlerImage = Actor.builder()
            .setSystem(system)
            .actorImage(ordersHandlerSource.content());

        // --------
        // Products
        // --------

        ApiDesc productApiDesc = ApiDesc.builder()
            .setPathType(TupleTypeExpr.createWithValues(List.of(StrType.SINGLETON, Int64Type.SINGLETON)))
            .setContextProvider(NorthwindHandlerFactory::emptyContextProvider)
            .build();
        ApiDesc productsApiDesc = ApiDesc.builder()
            .setPathType(TupleTypeExpr.createWithValues(List.of(StrType.SINGLETON)))
            .setQueryType(RecType.SINGLETON)
            .setContextProvider(NorthwindHandlerFactory::emptyContextProvider)
            .build();
        SourceString productsHandlerSource = sourceBroker.source(
            SourceFileBroker.append(SourceFileBroker.append(EXAMPLES_TORQSRC_ROOT, NORTHWIND), new FileName(FileType.SOURCE, "ProductsHandler.torq"))
        );
        ActorImage productsHandlerImage = Actor.builder()
            .setSystem(system)
            .actorImage(productsHandlerSource.content());

        // ---------
        // Suppliers
        // ---------

        ApiDesc supplierApiDesc = ApiDesc.builder()
            .setPathType(TupleTypeExpr.createWithValues(List.of(StrType.SINGLETON, Int64Type.SINGLETON)))
            .setContextProvider(NorthwindHandlerFactory::emptyContextProvider)
            .build();
        ApiDesc suppliersApiDesc = ApiDesc.builder()
            .setPathType(TupleTypeExpr.createWithValues(List.of(StrType.SINGLETON)))
            .setQueryType(RecType.SINGLETON)
            .setContextProvider(NorthwindHandlerFactory::emptyContextProvider)
            .build();
        SourceString suppliersHandlerSource = sourceBroker.source(
            SourceFileBroker.append(SourceFileBroker.append(EXAMPLES_TORQSRC_ROOT, NORTHWIND), new FileName(FileType.SOURCE, "SuppliersHandler.torq"))
        );
        ActorImage suppliersHandlerImage = Actor.builder()
            .setSystem(system)
            .actorImage(suppliersHandlerSource.content());

        // -----------
        // API Handler
        // -----------

        /*
         * This API system is rate limited to a total of 12,000 transactions per second. Order list query has its own
         * rate limiter because its throughput is much lower than the others as it returns 48 records where each record
         * is joined to a customer and an employee for a total of 97 queries per request. The other API routes share
         * the remaining rate limit set to 10,000 transactions per second.
         */
        RateLimiter sharedFiftyThousandLimit = RateLimiter.create(50_000);
        RateLimiter ordersTenThousandLimit = RateLimiter.create(10_000);

        // Benchmark
        //   This API system sustained 32,000 transactions per second with the server using cores 0-15 while
        //   occasionally hitting the rate limiter. The wrk2 command was sampling rates in the 10s or 1000s of
        //   milliseconds.
        //
        //   This API system could nearly sustain 32,000 transactions per second with the server using cores 0-7 but
        //   hit the rate limiter much more frequently. The wrk2 command was sampling rates in the 1000s or 10,000s of
        //   milliseconds.
        //
        // Server commands run in a command window:
        //   taskset -c 0-15 java -XX:+UseZGC -p ~/.torq/lib -m org.torqlang.examples/org.torqlang.examples.NorthwindServer
        //   taskset -c 0-7 java -XX:+UseZGC -p ~/.torq/lib -m org.torqlang.examples/org.torqlang.examples.NorthwindServer
        //
        // Test commands run concurrently in different command windows:
        //   taskset -c 16-31 wrk2 -t8 -c8 -d1m -R3000 --timeout 10s http://localhost:8080/api/orders
        //   taskset -c 16-31 wrk2 -t8 -c8 -d1m -R5000 --timeout 10s http://localhost:8080/api/employees
        //   taskset -c 16-31 wrk2 -t8 -c8 -d1m -R5000 --timeout 10s http://localhost:8080/api/customers
        //   taskset -c 16-31 wrk2 -t8 -c8 -d1m -R5000 --timeout 10s http://localhost:8080/api/product
        //   taskset -c 16-31 wrk2 -t8 -c8 -d1m -R7000 --timeout 10s http://localhost:8080/api/orders/41
        //   taskset -c 16-31 wrk2 -t8 -c8 -d1m -R7000 --timeout 10s http://localhost:8080/api/orders/41/details

        return ApiHandler.builder()
            .setRouter(ApiRouter.staticBuilder()
                .addRoute("/customers", customersHandlerImage, customersApiDesc, sharedFiftyThousandLimit)
                .addRoute("/customers/{id}", customersHandlerImage, customerApiDesc, sharedFiftyThousandLimit)
                .addRoute("/employees", employeesHandlerImage, employeesApiDesc, sharedFiftyThousandLimit)
                .addRoute("/employees/{id}", employeesHandlerImage, employeeApiDesc, sharedFiftyThousandLimit)
                .addRoute("/orders", ordersHandlerImage, ordersApiDesc, ordersTenThousandLimit)
                .addRoute("/orders/{id}", ordersHandlerImage, orderApiDesc, sharedFiftyThousandLimit)
                .addRoute("/orders/{id}/details", ordersHandlerImage, orderDetailsApiDesc, sharedFiftyThousandLimit)
                .addRoute("/products", productsHandlerImage, productsApiDesc, sharedFiftyThousandLimit)
                .addRoute("/products/{id}", productsHandlerImage, productApiDesc, sharedFiftyThousandLimit)
                .addRoute("/suppliers", suppliersHandlerImage, suppliersApiDesc, sharedFiftyThousandLimit)
                .addRoute("/suppliers/{id}", suppliersHandlerImage, supplierApiDesc, sharedFiftyThousandLimit)
                .build())
            .build();
    }

    private static CompleteRec emptyContextProvider(Request request) {
        return Rec.completeRecBuilder().build();
    }

}

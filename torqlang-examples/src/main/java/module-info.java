module org.torqlang.examples {

    requires org.torqlang.server;
    requires org.torqlang.local;
    requires org.torqlang.lang;
    requires org.torqlang.klvm;
    requires org.torqlang.util;

    requires org.eclipse.jetty.server;

    opens org.torqlang.examples.data.northwind;
    opens org.torqlang.examples.torqsrc.northwind;

    exports org.torqlang.examples;
}
